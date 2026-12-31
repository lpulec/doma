import { Service, signal } from '@angular/core';

export interface PageAction {
  readonly icon: string;
  readonly label: string;
  readonly run: () => void;
}

/** The main action of the current page. On a phone the shell shows it next to the navigation. */
@Service()
export class PageActionSlot {
  private readonly state = signal<PageAction | null>(null);

  readonly action = this.state.asReadonly();

  set(action: PageAction): void {
    this.state.set(action);
  }

  clear(): void {
    this.state.set(null);
  }
}
