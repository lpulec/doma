import { Component, input } from '@angular/core';

@Component({
  selector: 'doma-logo',
  template: `
    <svg viewBox="0 0 32 32" width="32" height="32" aria-hidden="true">
      <path class="house" d="M3 14 16 3l13 11v12a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3z" />
      <path class="door" d="M11 29v-8a5 5 0 0 1 10 0v8z" />
    </svg>
    @if (label()) {
      <span>Doma</span>
    }
  `,
  styles: `
    :host {
      display: inline-flex;
      align-items: center;
      gap: 10px;
      font-size: 1.375rem;
      font-weight: 800;
      letter-spacing: -0.02em;
    }
    .house {
      fill: var(--mat-sys-primary);
    }
    .door {
      fill: var(--mat-sys-tertiary);
    }
  `,
})
export class Logo {
  readonly label = input(true);
}
