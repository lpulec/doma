import { Component, input, output } from '@angular/core';
import { MatButton } from '@angular/material/button';

/**
 * Discard and save of the surrounding form. On a phone it covers the navigation,
 * from 768 px it stays at the bottom of the content.
 */
@Component({
  selector: 'doma-save-bar',
  imports: [MatButton],
  template: `
    <div class="spacer" aria-hidden="true"></div>
    <div class="bar">
      @if (conflicted()) {
        <div class="conflict" role="alert">
          <p>Seznam mezitím upravil někdo jiný.</p>
          <button matButton="outlined" type="button" (click)="reloaded.emit()">
            Načíst aktuální seznam
          </button>
        </div>
      } @else if (message(); as message) {
        <p class="error" role="alert">{{ message }}</p>
      }
      <div class="actions">
        <button matButton="outlined" type="button" (click)="discarded.emit()">
          {{ discardLabel() }}
        </button>
        <button matButton="filled" class="save" type="submit" [disabled]="busy()">
          {{ saveLabel() }}
        </button>
      </div>
    </div>
  `,
  styles: `
    .spacer {
      height: 24px;
    }
    .bar {
      position: fixed;
      z-index: 11;
      inset: auto 0 0;
      display: grid;
      align-content: center;
      gap: 8px;
      min-height: 104px;
      padding: 12px 20px max(16px, env(safe-area-inset-bottom));
      background: var(--mat-sys-surface-container-low);
      box-shadow: 0 -4px 16px rgb(0 0 0 / 12%);
    }
    .actions {
      display: flex;
      gap: 10px;
    }
    .save {
      flex: 1;
    }
    .conflict {
      display: grid;
      justify-items: start;
      gap: 8px;
    }
    .error,
    .conflict p {
      color: var(--mat-sys-error);
    }
    @media (width >= 768px) {
      .bar {
        position: sticky;
        bottom: 12px;
        min-height: 0;
        max-width: 720px;
        margin-inline: auto;
        padding: 12px 16px;
        border-radius: var(--doma-shape-card);
      }
    }
  `,
})
export class SaveBar {
  readonly saveLabel = input('Uložit změny');
  readonly discardLabel = input('Zahodit');
  readonly busy = input(false);
  readonly message = input<string>();
  readonly conflicted = input(false);
  readonly discarded = output();
  readonly reloaded = output();
}
