import { Component, input } from '@angular/core';

@Component({
  selector: 'doma-empty-state',
  template: `
    <div class="plate" aria-hidden="true">
      <span class="material-symbols-outlined">{{ icon() }}</span>
    </div>
    <h2>{{ title() }}</h2>
    <p>{{ text() }}</p>
  `,
  styles: `
    :host {
      display: grid;
      justify-items: center;
      gap: 8px;
      padding: 48px 0;
      text-align: center;
    }
    .plate {
      display: grid;
      place-items: center;
      width: 108px;
      height: 108px;
      margin-bottom: 12px;
      border-radius: var(--doma-shape-arch);
      background: var(--mat-sys-tertiary-container);
      color: var(--mat-sys-on-tertiary-container);
    }
    .plate span {
      font-size: 48px;
    }
    h2 {
      font-size: 1.25rem;
      font-weight: 700;
    }
    p {
      color: var(--mat-sys-on-surface-variant);
    }
  `,
})
export class EmptyState {
  readonly icon = input.required<string>();
  readonly title = input.required<string>();
  readonly text = input.required<string>();
}
