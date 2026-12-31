import { Component } from '@angular/core';

/** A pulsing placeholder. Set its size and shape from the outside. */
@Component({
  selector: 'doma-skeleton',
  template: '',
  host: { 'aria-hidden': 'true' },
  styles: `
    :host {
      display: block;
      height: 1em;
      border-radius: 8px;
      background: var(--mat-sys-surface-container-highest);
      animation: pulse 1.2s ease-in-out infinite alternate;
    }
    @keyframes pulse {
      to {
        opacity: 0.45;
      }
    }
    @media (prefers-reduced-motion: reduce) {
      :host {
        animation: none;
      }
    }
  `,
})
export class Skeleton {}
