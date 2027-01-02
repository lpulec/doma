import { Component, computed, input, output } from '@angular/core';
import { FieldTree } from '@angular/forms/signals';
import { IngredientDraft } from '../../../shared/ingredients/ingredient-draft';
import { IngredientFields } from '../../../shared/ingredients/ingredient-fields';
import { ItemDraft } from '../data/shopping-list-draft';

/** One item of a list: its text, which turns into fields, and the check box of a stored one. */
@Component({
  selector: 'doma-item-row',
  imports: [IngredientFields],
  template: `
    @if (open()) {
      <div class="editor" role="group" [attr.aria-label]="'Položka ' + name()">
        <doma-ingredient-fields
          [field]="draftField()"
          [units]="units()"
          nameLabel="Název položky"
          [removeLabel]="'Odebrat položku ' + name()"
          (removed)="removed.emit()"
          (keydown.enter)="enter($event)"
        />
      </div>
    } @else {
      <div class="row" [class.checked]="checked()">
        <button
          type="button"
          class="text"
          [attr.aria-label]="'Upravit položku ' + name()"
          [attr.aria-describedby]="amountId()"
          (click)="opened.emit()"
        >
          <span class="amount" [id]="amountId()">{{ amount() }}</span>
          <span class="name">{{ field().name().value() }}</span>
        </button>
        @if (checkable()) {
          <label class="check">
            <input
              type="checkbox"
              [checked]="checked()"
              [attr.aria-label]="'V košíku: ' + name()"
              (change)="toggle($event)"
            />
          </label>
        }
      </div>
      @if (error(); as message) {
        <p class="error">{{ message }}</p>
      }
    }
  `,
  styles: `
    :host {
      display: block;
    }
    .editor {
      container-type: inline-size;
      --doma-ingredient-columns: minmax(0, 2fr) minmax(0, 3fr) 48px;
      margin: 4px;
      padding: 12px 8px;
      border-radius: var(--doma-shape-control);
      background: var(--mat-sys-secondary-container);
    }
    .row {
      display: flex;
      min-height: 52px;
    }
    .text {
      display: flex;
      flex: 1;
      min-width: 0;
      text-align: start;
      cursor: text;
    }
    .amount {
      display: flex;
      flex: none;
      align-items: center;
      justify-content: flex-end;
      width: 88px;
      padding: 6px 12px 6px 4px;
      border-right: 2px solid var(--mat-sys-secondary-container);
      font-weight: 700;
      text-align: end;
      color: var(--mat-sys-primary);
    }
    .name {
      align-self: center;
      min-width: 0;
      padding: 8px 8px 8px 16px;
      overflow-wrap: anywhere;
    }
    .checked .amount,
    .checked .name {
      color: var(--mat-sys-on-surface-variant);
      text-decoration: line-through;
    }
    .check {
      display: grid;
      flex: none;
      place-items: center;
      width: 64px;
      min-height: 48px;
      cursor: pointer;
    }
    input {
      display: grid;
      place-items: center;
      width: 28px;
      height: 28px;
      margin: 0;
      border: 2px solid var(--mat-sys-outline);
      border-radius: 8px;
      appearance: none;
      cursor: pointer;
    }
    input:checked {
      border-color: var(--mat-sys-primary);
      background: var(--mat-sys-primary);
    }
    input:checked::after {
      content: '';
      width: 6px;
      height: 12px;
      margin-top: -3px;
      border: solid var(--mat-sys-on-primary);
      border-width: 0 3px 3px 0;
      transform: rotate(45deg);
    }
    .error {
      padding: 0 16px 8px 104px;
      font-size: 0.8125rem;
      color: var(--mat-sys-error);
    }
  `,
})
export class ItemRow {
  readonly field = input.required<FieldTree<ItemDraft>>();
  readonly units = input.required<readonly string[]>();
  readonly open = input(false);
  /** Only a stored item can be checked off. */
  readonly checkable = input(false);
  readonly checked = input(false);

  readonly opened = output();
  readonly removed = output();
  readonly toggled = output<boolean>();
  /** Enter pressed in one of the text fields. */
  readonly entered = output();

  protected readonly draftField = computed(
    () => this.field() as unknown as FieldTree<IngredientDraft>,
  );
  protected readonly name = computed(() => this.field().name().value().trim() || 'bez názvu');
  protected readonly amount = computed(() => {
    const amount = this.field().amount().value();
    return [amount, this.field().unit().value()].filter(Boolean).join(' ');
  });
  protected readonly amountId = computed(() => `amount-${this.field().key().value()}`);
  /** Shown under a closed row which saving has found wrong. */
  protected readonly error = computed(() => {
    const { name, amount, unit } = this.field();
    return [name, amount, unit]
      .filter((field) => field().touched())
      .flatMap((field) => field().errors())
      .find(({ message }) => message)?.message;
  });

  protected toggle(event: Event): void {
    this.toggled.emit((event.target as HTMLInputElement).checked);
  }

  /** Enter would submit the whole list. In the unit select it chooses the unit. */
  protected enter(event: Event): void {
    if (event.target instanceof HTMLInputElement) {
      event.preventDefault();
      this.entered.emit();
    }
  }
}
