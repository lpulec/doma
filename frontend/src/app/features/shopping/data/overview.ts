import { Service, signal } from '@angular/core';

/** Tells the overview, which stays next to a list, that it is out of date. */
@Service()
export class Overview {
  private readonly count = signal(0);

  readonly changes = this.count.asReadonly();

  changed(): void {
    this.count.update((count) => count + 1);
  }
}
