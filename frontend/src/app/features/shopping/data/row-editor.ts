import { WritableSignal } from '@angular/core';
import { FieldTree } from '@angular/forms/signals';
import { isBlank } from '../../../shared/ingredients/ingredient-draft';
import { emptyItem, ListDraft } from './shopping-list-draft';

/** The row which is open: the key of an item, or the name of the list. */
export const NAME_ROW = 'name';

/** Opens one row of a list at a time. A row left completely empty is dropped. */
export class RowEditor<T extends ListDraft> {
  constructor(
    private readonly model: WritableSignal<T>,
    private readonly form: FieldTree<ListDraft>,
    readonly openKey: WritableSignal<string | null>,
  ) {}

  /** Returns false when the open row has an error and therefore stays open. */
  close(): boolean {
    const key = this.openKey();
    if (key === null) {
      return true;
    }
    const index = this.model().items.findIndex((row) => row.key === key);
    const row = this.model().items[index];
    if (row && isBlank(row)) {
      this.drop(key);
      return true;
    }
    const field = key === NAME_ROW ? this.form.name : this.form.items[index];
    if (field?.().invalid()) {
      field().markAsTouched();
      return false;
    }
    this.openKey.set(null);
    return true;
  }

  open(key: string): boolean {
    if (this.openKey() === key) {
      return true;
    }
    if (!this.close()) {
      return false;
    }
    this.openKey.set(key);
    return true;
  }

  /** Opens a new empty row at the end, or the one which is already open. */
  add(): string | undefined {
    const current = this.model().items.find((row) => row.key === this.openKey());
    if (current && isBlank(current)) {
      return current.key;
    }
    if (!this.close()) {
      return undefined;
    }
    const item = emptyItem();
    this.model.update((draft) => ({ ...draft, items: [...draft.items, item] }));
    this.openKey.set(item.key);
    return item.key;
  }

  drop(key: string): void {
    if (this.openKey() === key) {
      this.openKey.set(null);
    }
    this.model.update((draft) => ({
      ...draft,
      items: draft.items.filter((row) => row.key !== key),
    }));
  }
}
