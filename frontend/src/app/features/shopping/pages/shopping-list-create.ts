import { afterNextRender, Component, computed, inject, Injector, signal } from '@angular/core';
import { form, FormField, FormRoot, ValidationError } from '@angular/forms/signals';
import { MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatError, MatFormField, MatLabel } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { IngredientUnitsApi } from '../../../core/api/ingredient-units';
import { toSubmissionErrors } from '../../../core/http/submission-errors';
import { isBlank } from '../../../shared/ingredients/ingredient-draft';
import { confirmDiscard } from '../data/confirm-discard';
import { Overview } from '../data/overview';
import { RowEditor } from '../data/row-editor';
import { ShoppingListApi } from '../data/shopping-list-api';
import {
  emptyItem,
  ListDraft,
  listRules,
  serverFields,
  toCreateRequest,
} from '../data/shopping-list-draft';
import { ItemRow } from '../ui/item-row';
import { Paper } from '../ui/paper';
import { SaveBar } from '../ui/save-bar';

const OVERVIEW = '/nakupni-seznamy';

/** A list typed by hand, without recipes and plans. */
@Component({
  selector: 'doma-shopping-list-create',
  imports: [
    FormField,
    FormRoot,
    ItemRow,
    MatError,
    MatFormField,
    MatIconButton,
    MatInput,
    MatLabel,
    Paper,
    RouterLink,
    SaveBar,
  ],
  template: `
    <div class="flex items-center gap-2 pr-14 md:pr-0">
      <a matIconButton class="lg:hidden!" [routerLink]="back" aria-label="Zpět na nákupní seznamy">
        <span class="material-symbols-outlined" aria-hidden="true">arrow_back</span>
      </a>
      <h1>Nový nákupní seznam</h1>
    </div>

    <form class="mt-4" [formRoot]="form">
      <doma-paper>
        <div class="px-4 pt-4 pb-2">
          <mat-form-field class="w-full" appearance="outline" subscriptSizing="dynamic">
            <mat-label>Název seznamu</mat-label>
            <input
              matInput
              autocomplete="off"
              [formField]="form.name"
              (keydown.enter)="$event.preventDefault()"
            />
            <mat-error>{{ form.name().errors()[0]?.message }}</mat-error>
          </mat-form-field>
        </div>
        <ul aria-label="Položky">
          @for (row of rows(); track row.key) {
            <li [attr.data-key]="row.key">
              <doma-item-row
                [field]="row.field"
                [units]="units()"
                [open]="openKey() === row.key"
                (opened)="openRow(row.key)"
                (removed)="editor.drop(row.key)"
                (entered)="enter(row.key)"
              />
            </li>
          }
        </ul>
        <button type="button" class="add" (click)="addItem()">
          <span class="material-symbols-outlined" aria-hidden="true">add</span>
          Přidat položku
        </button>
      </doma-paper>
      <doma-save-bar
        saveLabel="Vytvořit seznam"
        discardLabel="Zrušit"
        [busy]="form().submitting()"
        [message]="formError()"
        (discarded)="cancel()"
      />
    </form>
  `,
  styles: `
    :host {
      display: block;
    }
    .add {
      display: flex;
      align-items: center;
      gap: 16px;
      width: 100%;
      min-height: 52px;
      padding-left: 32px;
      color: var(--mat-sys-on-surface-variant);
      cursor: pointer;
    }
  `,
  host: { '(window:beforeunload)': 'warnBeforeUnload($event)' },
})
export class ShoppingListCreate {
  private readonly api = inject(ShoppingListApi);
  private readonly overview = inject(Overview);
  private readonly router = inject(Router);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  private readonly injector = inject(Injector);

  protected readonly back = OVERVIEW;
  private readonly unitList = inject(IngredientUnitsApi).units();
  protected readonly units = computed(() =>
    this.unitList.hasValue() ? this.unitList.value().units : [],
  );

  private readonly first = emptyItem();
  protected readonly openKey = signal<string | null>(this.first.key);
  private readonly model = signal<ListDraft>({ name: '', items: [this.first] });
  protected readonly form = form(this.model, (path) => listRules(path, () => this.units(), 1), {
    submission: {
      action: () => this.save(),
      onInvalid: () => this.focusInvalid(),
    },
  });
  protected readonly editor = new RowEditor(this.model, this.form, this.openKey);
  protected readonly rows = computed(() =>
    this.model().items.map((item, index) => ({ key: item.key, field: this.form.items[index] })),
  );
  protected readonly formError = computed(() => {
    const items = this.form.items();
    const errors = [...this.form().errors(), ...(items.touched() ? items.errors() : [])];
    return errors.find(({ message }) => message)?.message;
  });
  private created = false;

  constructor() {
    afterNextRender(() => this.form.name().focusBoundControl());
  }

  canLeave(): boolean | Promise<boolean> {
    return !this.hasContent() || confirmDiscard(this.dialog);
  }

  protected warnBeforeUnload(event: Event): void {
    if (this.hasContent()) {
      event.preventDefault();
    }
  }

  protected openRow(key: string): void {
    if (this.editor.open(key)) {
      this.focusRow(key);
    }
  }

  protected addItem(): void {
    const key = this.editor.add();
    if (key) {
      this.focusRow(key);
    }
  }

  protected enter(key: string): void {
    const row = this.model().items.find((item) => item.key === key);
    if (row && !isBlank(row)) {
      this.addItem();
    }
  }

  protected cancel(): void {
    void this.router.navigateByUrl(OVERVIEW);
  }

  private hasContent(): boolean {
    const { name, items } = this.model();
    return !this.created && (!!name.trim() || !items.every(isBlank));
  }

  private async save(): Promise<ValidationError.WithOptionalFieldTree[] | undefined> {
    try {
      const list = await firstValueFrom(this.api.add(toCreateRequest(this.model())));
      this.created = true;
      this.overview.changed();
      this.snackBar.open(`${list.name}: vytvořeno`, undefined, { duration: 5000 });
      await this.router.navigateByUrl(OVERVIEW, { replaceUrl: true });
      return undefined;
    } catch (error) {
      afterNextRender(() => this.focusInvalid(), { injector: this.injector });
      return toSubmissionErrors(error, serverFields(this.form));
    }
  }

  private focusInvalid(): void {
    this.form().markAsTouched();
    if (this.form.name().invalid()) {
      this.form.name().focusBoundControl();
      return;
    }
    const index = this.model().items.findIndex((_, position) =>
      this.form.items[position]().invalid(),
    );
    const key = this.model().items[index]?.key;
    if (key) {
      this.openKey.set(key);
      this.focusRow(key);
    }
  }

  private focusRow(key: string): void {
    afterNextRender(
      () => {
        const index = this.model().items.findIndex((row) => row.key === key);
        this.form.items[index]?.name().focusBoundControl();
      },
      { injector: this.injector },
    );
  }
}
