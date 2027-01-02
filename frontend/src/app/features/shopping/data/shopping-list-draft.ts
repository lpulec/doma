import { applyEach, FieldTree, SchemaPathTree, validate } from '@angular/forms/signals';
import {
  emptyIngredient,
  IngredientDraft,
  ingredientRules,
  invalid,
  isBlank,
  toIngredient,
  toIngredientDraft,
  tooLong,
} from '../../../shared/ingredients/ingredient-draft';
import {
  CreateShoppingListRequest,
  ShoppingList,
  UpdateShoppingListRequest,
} from './shopping-list-api';

export interface ItemDraft extends IngredientDraft {
  /** Identifies the row on the screen, the ID for a stored item. */
  readonly key: string;
  /** Missing for a new item. */
  readonly id: string;
}

export interface ListDraft {
  readonly name: string;
  readonly items: ItemDraft[];
}

/** A draft together with what it was started from. */
export interface EditedList extends ListDraft {
  readonly listId: string;
  readonly version: number;
  readonly original: string;
}

const MAX_ITEMS = 500;
let lastKey = 0;

export const emptyItem = (): ItemDraft => ({
  ...emptyIngredient(),
  key: `new-${++lastKey}`,
  id: '',
});

/** Blank rows are left out. */
const sentItems = (draft: ListDraft) => draft.items.filter((row) => !isBlank(row));

/** What saving would send, to tell whether anything has changed. */
const content = (draft: ListDraft): string =>
  JSON.stringify([
    draft.name.trim(),
    sentItems(draft).map(({ id, name, amount, unit }) => [id, name.trim(), amount.trim(), unit]),
  ]);

export function toDraft(list: ShoppingList | undefined): EditedList {
  const draft = {
    name: list?.name ?? '',
    items: (list?.items ?? []).map((item) => ({
      ...toIngredientDraft(item),
      key: item.id,
      id: item.id,
    })),
  };
  return {
    ...draft,
    listId: list?.id ?? '',
    version: list?.version ?? 0,
    original: content(draft),
  };
}

export const isChanged = (draft: EditedList): boolean => content(draft) !== draft.original;

export const toCreateRequest = (draft: ListDraft): CreateShoppingListRequest => ({
  name: draft.name.trim(),
  items: sentItems(draft).map(toIngredient),
});

export const toUpdateRequest = (draft: EditedList): UpdateShoppingListRequest => ({
  name: draft.name.trim(),
  version: draft.version,
  items: sentItems(draft).map((row) => ({
    ...(row.id ? { id: row.id } : {}),
    ...toIngredient(row),
  })),
});

export function listRules<T extends ListDraft>(
  path: SchemaPathTree<T>,
  units: () => readonly string[],
  minItems: 0 | 1,
): void {
  const list = path as unknown as SchemaPathTree<ListDraft>;
  validate(list.name, ({ value }) =>
    value().trim() ? tooLong(value(), 100) : invalid('Vyplňte název seznamu.'),
  );
  validate(list.items, ({ value }) => {
    const count = value().filter((row) => !isBlank(row)).length;
    if (count < minItems) {
      return invalid('Přidejte aspoň jednu položku.');
    }
    return count > MAX_ITEMS ? invalid(`Seznam může mít nejvýše ${MAX_ITEMS} položek.`) : undefined;
  });
  applyEach(list.items, (row) =>
    ingredientRules(row, {
      units,
      mayBeBlank: () => true,
      nameRequired: 'Vyplňte název položky.',
    }),
  );
}

/** Fields of the form by their names in server errors. The server numbers only the sent rows. */
export function serverFields(form: FieldTree<ListDraft>): Record<string, FieldTree<unknown>> {
  const rows = form()
    .value()
    .items.flatMap((row, index) => (isBlank(row) ? [] : [form.items[index]]));
  return {
    name: form.name,
    items: form.items,
    ...Object.fromEntries(
      rows.flatMap((row, index) => [
        [`items[${index}].id`, row.name],
        [`items[${index}].name`, row.name],
        [`items[${index}].amount`, row.amount],
        [`items[${index}].unit`, row.unit],
      ]),
    ),
  };
}
