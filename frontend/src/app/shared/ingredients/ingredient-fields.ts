import { Component, input, output } from '@angular/core';
import { FieldTree, FormField } from '@angular/forms/signals';
import { MatIconButton } from '@angular/material/button';
import { MatError, MatFormField, MatLabel } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatOption, MatSelect } from '@angular/material/select';
import { IngredientDraft } from './ingredient-draft';

/** The fields of one ingredient: name, amount and unit, and a button to remove it. */
@Component({
  selector: 'doma-ingredient-fields',
  imports: [
    FormField,
    MatError,
    MatFormField,
    MatIconButton,
    MatInput,
    MatLabel,
    MatOption,
    MatSelect,
  ],
  template: `
    <mat-form-field class="name" appearance="outline" subscriptSizing="dynamic">
      <mat-label>{{ nameLabel() }}</mat-label>
      <input matInput autocomplete="off" [formField]="field().name" />
      <mat-error>{{ field().name().errors()[0]?.message }}</mat-error>
    </mat-form-field>
    <mat-form-field appearance="outline" subscriptSizing="dynamic">
      <mat-label>Množství</mat-label>
      <input matInput inputmode="decimal" autocomplete="off" [formField]="field().amount" />
      <mat-error>{{ field().amount().errors()[0]?.message }}</mat-error>
    </mat-form-field>
    <mat-form-field appearance="outline" subscriptSizing="dynamic">
      <mat-label>Jednotka</mat-label>
      <mat-select [formField]="field().unit">
        <mat-option [value]="null">Bez jednotky</mat-option>
        @for (unit of units(); track unit) {
          <mat-option [value]="unit">{{ unit }}</mat-option>
        }
      </mat-select>
      <mat-error>{{ field().unit().errors()[0]?.message }}</mat-error>
    </mat-form-field>
    <button matIconButton type="button" [attr.aria-label]="removeLabel()" (click)="removed.emit()">
      <span class="material-symbols-outlined" aria-hidden="true">delete</span>
    </button>
  `,
  host: { class: 'ingredient' },
  styles: `
    :host {
      display: grid;
      grid-template-columns: var(--doma-ingredient-columns, minmax(0, 1fr) minmax(0, 1fr) 48px);
      gap: 10px 8px;
      align-items: start;
      width: 100%;
    }
    .name {
      grid-column: 1 / -1;
    }
    button {
      margin-top: 5px;
    }
    /* By the width around the fields, which is narrower than the window next to another column. */
    @container (width >= 520px) {
      :host {
        grid-template-columns: minmax(0, 1fr) 132px 156px 48px;
      }
      .name {
        grid-column: auto;
      }
    }
  `,
})
export class IngredientFields {
  readonly field = input.required<FieldTree<IngredientDraft>>();
  readonly units = input.required<readonly string[]>();
  readonly removeLabel = input.required<string>();
  readonly nameLabel = input('Název ingredience');
  readonly removed = output();
}
