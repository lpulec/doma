import { Component, input, output } from '@angular/core';
import { MatButton } from '@angular/material/button';

@Component({
  selector: 'doma-error-state',
  imports: [MatButton],
  template: `
    <h2>{{ title() }}</h2>
    <p>{{ text() }}</p>
    <button matButton="outlined" type="button" (click)="retry.emit()">Zkusit znovu</button>
  `,
  host: { role: 'alert' },
  styles: `
    :host {
      display: grid;
      justify-items: center;
      gap: 8px;
      padding: 48px 0;
      text-align: center;
    }
    h2 {
      font-size: 1.25rem;
      font-weight: 700;
    }
    p {
      margin-bottom: 12px;
      color: var(--mat-sys-on-surface-variant);
    }
  `,
})
export class ErrorState {
  readonly title = input.required<string>();
  readonly text = input('Zkontrolujte připojení a zkuste to znovu.');
  readonly retry = output();
}
