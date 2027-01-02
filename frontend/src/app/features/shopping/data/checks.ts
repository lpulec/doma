import { signal } from '@angular/core';

interface CheckActions {
  readonly send: (listId: string, itemId: string, checked: boolean) => Promise<void>;
  readonly saved: (listId: string, itemId: string, checked: boolean) => void;
  readonly failed: (error: unknown) => void;
}

/**
 * Checking off of items, shown before the server confirms it. Requests for one item go one after
 * another and the last choice wins, different items do not wait for each other.
 */
export class Checks {
  private readonly wanted = signal<ReadonlyMap<string, boolean>>(new Map());
  private readonly running = new Map<string, Promise<void>>();
  private held: Promise<unknown> | undefined;

  constructor(private readonly actions: CheckActions) {}

  /** The choice which is on its way, nothing when the server has the last one. */
  pending(itemId: string): boolean | undefined {
    return this.wanted().get(itemId);
  }

  set(listId: string, itemId: string, checked: boolean): void {
    this.wanted.update((wanted) => new Map(wanted).set(itemId, checked));
    if (!this.running.has(itemId)) {
      this.running.set(itemId, this.run(listId, itemId, checked));
    }
  }

  /** Waits for all checks on their way. */
  async settled(): Promise<void> {
    while (this.running.size > 0) {
      await Promise.all(this.running.values());
    }
  }

  /** Further checks are not sent before the request ends, so that its response is not older. */
  holdUntil(request: Promise<unknown>): void {
    const done = request.catch(() => undefined).then(() => void (this.held = undefined));
    this.held = done;
  }

  private async run(listId: string, itemId: string, checked: boolean): Promise<void> {
    try {
      let next: boolean | undefined = checked;
      while (next !== undefined) {
        if (this.held) {
          await this.held;
        }
        const sent: boolean = next;
        await this.actions.send(listId, itemId, sent);
        this.actions.saved(listId, itemId, sent);
        const wanted = this.pending(itemId);
        next = wanted === sent ? undefined : wanted;
      }
    } catch (error) {
      this.actions.failed(error);
    } finally {
      this.running.delete(itemId);
      this.wanted.update((wanted) => {
        const rest = new Map(wanted);
        rest.delete(itemId);
        return rest;
      });
    }
  }
}
