import { Component, input, output } from '@angular/core';
import { MatButton } from '@angular/material/button';

/** On a phone above the navigation, from 768 px at the bottom of the content. */
@Component({
  selector: 'doma-selection-bar',
  imports: [MatButton],
  template: `
    <div class="spacer" aria-hidden="true"></div>
    <section class="bar" aria-label="Výběr pro nákupní seznam">
      <div class="summary">
        <p role="status">Vybráno: {{ count() }}</p>
        <button matButton type="button" (click)="cleared.emit()">Zrušit výběr</button>
      </div>
      @if (limit(); as limit) {
        <p class="limit" role="status">{{ limit }}</p>
      }
      <button matButton="filled" type="button" (click)="create.emit()">
        Vytvořit nákupní seznam
      </button>
    </section>
  `,
  styles: `
    .spacer {
      height: 96px;
    }
    .bar {
      position: fixed;
      z-index: 9;
      inset: auto 12px calc(max(18px, env(safe-area-inset-bottom)) + 84px);
      display: grid;
      gap: 4px;
      padding: 8px 12px 12px;
      border: 1px solid var(--mat-sys-outline-variant);
      border-radius: var(--doma-shape-card);
      background: var(--mat-sys-surface-container-low);
      box-shadow: 0 6px 20px rgb(0 0 0 / 20%);
    }
    .summary {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-weight: 700;
    }
    .limit {
      font-size: 0.875rem;
    }
    @media (width >= 768px) {
      .spacer {
        height: 16px;
      }
      .bar {
        position: sticky;
        bottom: 12px;
        grid-template-columns: 1fr auto;
        align-items: center;
      }
      .summary {
        justify-content: flex-start;
        gap: 16px;
      }
      .limit {
        grid-column: 1 / -1;
        grid-row: 2;
      }
    }
  `,
})
export class SelectionBar {
  readonly count = input.required<number>();
  readonly limit = input<string>();
  readonly cleared = output();
  readonly create = output();
}
