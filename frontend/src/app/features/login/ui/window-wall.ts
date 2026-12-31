import { Component } from '@angular/core';

/** The front of a house with a few lit windows. Purely decorative. */
@Component({
  selector: 'doma-window-wall',
  template: `
    @for (window of windows; track $index) {
      <span [class.lit]="window"></span>
    }
  `,
  host: { 'aria-hidden': 'true' },
  styles: `
    :host {
      display: grid;
      grid-template-columns: repeat(5, 40px);
      place-content: center;
      gap: 12px 14px;
      height: 196px;
      border-radius: 0 0 32px 32px;
      background: var(--mat-sys-primary-container);
    }
    span {
      height: 56px;
      border-radius: 20px 20px 6px 6px;
      background: var(--mat-sys-primary);
      opacity: 0.88;
    }
    span.lit {
      background: var(--mat-sys-tertiary);
      opacity: 1;
    }
    span:nth-child(n + 11) {
      display: none;
    }
    @media (width >= 1024px) {
      :host {
        grid-template-columns: repeat(4, 66px);
        gap: 22px 20px;
        height: auto;
        border-radius: var(--doma-shape-panel);
      }
      span {
        height: 92px;
        border-radius: 33px 33px 8px 8px;
      }
      span:nth-child(n + 11) {
        display: block;
      }
    }
  `,
})
export class WindowWall {
  private readonly lit = new Set([1, 3, 7, 9, 12, 14]);
  protected readonly windows = Array.from({ length: 16 }, (_, index) => this.lit.has(index));
}
