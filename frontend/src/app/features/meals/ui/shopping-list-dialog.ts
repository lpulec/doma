import { Component, computed, inject, signal } from '@angular/core';
import { form, FormField, FormRoot, validate, ValidationError } from '@angular/forms/signals';
import { MatButton } from '@angular/material/button';
import {
  MAT_DIALOG_DATA,
  MatDialogActions,
  MatDialogClose,
  MatDialogContent,
  MatDialogRef,
  MatDialogTitle,
} from '@angular/material/dialog';
import { MatError, MatFormField, MatLabel } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { toSubmissionErrors } from '../../../core/http/submission-errors';
import { invalid, tooLong } from '../../../shared/ingredients/ingredient-draft';

export interface ShoppingListDialogData {
  readonly offeredName: string;
  /**
   * Resolves with nothing when the list has been created, or with an explanation when the selection
   * has to change first. Rejects on other failures.
   */
  readonly create: (name: string) => Promise<string | undefined>;
  /** False once nothing is left of the selection. */
  readonly canCreate: () => boolean;
}

/** Closes with `true` when the list has been created. */
@Component({
  selector: 'doma-shopping-list-dialog',
  imports: [
    FormField,
    FormRoot,
    MatButton,
    MatDialogActions,
    MatDialogClose,
    MatDialogContent,
    MatDialogTitle,
    MatError,
    MatFormField,
    MatInput,
    MatLabel,
  ],
  template: `
    <h2 mat-dialog-title>Nový nákupní seznam</h2>
    <form [formRoot]="form">
      <mat-dialog-content>
        <mat-form-field class="w-full" appearance="outline" subscriptSizing="dynamic">
          <mat-label>Název seznamu</mat-label>
          <input matInput autocomplete="off" [formField]="form.name" />
          <mat-error>{{ form.name().errors()[0]?.message }}</mat-error>
        </mat-form-field>
        @if (problem() || formError(); as message) {
          <p class="error" role="alert">{{ message }}</p>
        }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button matButton type="button" [mat-dialog-close]="false">Zrušit</button>
        <button matButton="filled" type="submit" [disabled]="form().submitting() || !canCreate()">
          Vytvořit seznam
        </button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `
    mat-form-field {
      margin-top: 6px;
    }
    .error {
      margin-top: 8px;
      color: var(--mat-sys-error);
    }
  `,
})
export class ShoppingListDialog {
  private readonly data = inject<ShoppingListDialogData>(MAT_DIALOG_DATA);
  private readonly ref = inject<MatDialogRef<ShoppingListDialog, boolean>>(MatDialogRef);

  protected readonly problem = signal<string | undefined>(undefined);
  protected readonly canCreate = computed(() => this.data.canCreate());
  private readonly model = signal({ name: this.data.offeredName });
  protected readonly form = form(
    this.model,
    (path) => {
      validate(path.name, ({ value }) =>
        value().trim() ? tooLong(value(), 100) : invalid('Vyplňte název seznamu.'),
      );
    },
    {
      submission: {
        action: async (): Promise<ValidationError.WithOptionalFieldTree[] | undefined> => {
          this.problem.set(undefined);
          try {
            const problem = await this.data.create(this.model().name.trim());
            if (problem) {
              this.problem.set(problem);
            } else {
              this.ref.close(true);
            }
            return undefined;
          } catch (error) {
            return toSubmissionErrors(error, { name: this.form.name });
          }
        },
      },
    },
  );
  protected readonly formError = computed(
    () =>
      this.form()
        .errors()
        .find(({ message }) => message)?.message,
  );
}
