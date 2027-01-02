import { computed, inject, linkedSignal, Service, WritableSignal } from '@angular/core';
import { Session } from '../../../core/auth/session';

export const MAX_RECIPES = 50;
export const MAX_MEAL_PLANS = 10;

interface Named {
  readonly id: string;
  readonly name: string;
}

/** Things chosen for a shopping list, in the order they were chosen. */
export class Selection {
  protected readonly state: WritableSignal<ReadonlyMap<string, string>>;

  readonly ids = computed(() => [...this.state().keys()]);
  readonly names = computed(() => [...this.state().values()]);
  readonly count = computed(() => this.state().size);
  readonly isFull = computed(() => this.count() >= this.max);

  /** Starts again whenever `owner` changes. */
  constructor(
    readonly max: number,
    owner: () => string = () => '',
  ) {
    this.state = linkedSignal<string, ReadonlyMap<string, string>>({
      source: owner,
      computation: () => new Map(),
    });
  }

  has(id: string): boolean {
    return this.state().has(id);
  }

  toggle({ id, name }: Named): void {
    this.state.update((chosen) => {
      const next = new Map(chosen);
      if (!next.delete(id) && next.size < this.max) {
        next.set(id, name);
      }
      return next;
    });
  }

  nameOf(id: string): string | undefined {
    return this.state().get(id);
  }

  remove(id: string): void {
    this.state.update((chosen) => {
      const next = new Map(chosen);
      next.delete(id);
      return next;
    });
  }

  clear(): void {
    this.state.set(new Map());
  }
}

/** Recipes stay chosen while moving between pages, recipes and tabs. */
@Service()
export class RecipeSelection extends Selection {
  constructor() {
    const session = inject(Session);
    super(MAX_RECIPES, () => `${session.user()?.email}|${session.householdId()}`);
  }
}
