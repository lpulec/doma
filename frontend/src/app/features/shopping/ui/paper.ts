import { Component } from '@angular/core';

/** A sheet of paper with a coloured top edge. */
@Component({
  selector: 'doma-paper',
  template: '<ng-content />',
  styles: `
    :host {
      display: block;
      max-width: 720px;
      margin-inline: auto;
      padding-bottom: 12px;
      border-top: 6px solid var(--mat-sys-primary);
      border-radius: 4px 4px var(--doma-shape-card) var(--doma-shape-card);
      background: var(--mat-sys-surface-container-low);
      box-shadow: 0 4px 16px rgb(0 0 0 / 10%);
    }
  `,
})
export class Paper {}
