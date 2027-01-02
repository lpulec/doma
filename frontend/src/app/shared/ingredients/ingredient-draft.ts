import { SchemaPath, SchemaPathTree, validate } from '@angular/forms/signals';
import { formatAmount, isAmount, parseAmount } from './amount';

/** The shape of an ingredient of a recipe and of an item of a shopping list in the contract. */
export interface IngredientValue {
  readonly name: string;
  readonly amount?: number;
  readonly unit?: string;
}

/** An ingredient as it is being typed. */
export interface IngredientDraft {
  readonly name: string;
  readonly amount: string;
  readonly unit: string | null;
}

export const emptyIngredient = (): IngredientDraft => ({
  name: '',
  amount: '',
  unit: null,
});

export const isBlank = ({ name, amount, unit }: IngredientDraft): boolean =>
  !name.trim() && !amount.trim() && !unit;

export const toIngredientDraft = ({ name, amount, unit }: IngredientValue): IngredientDraft => ({
  name,
  amount: amount === undefined ? '' : formatAmount(amount),
  unit: unit ?? null,
});

/** Expects a valid draft. */
export const toIngredient = ({ name, amount, unit }: IngredientDraft): IngredientValue => ({
  name: name.trim(),
  ...(amount.trim() ? { amount: parseAmount(amount) } : {}),
  ...(unit ? { unit } : {}),
});

export const invalid = (message: string) => ({ kind: 'invalid', message });

export const tooLong = (text: string, max: number) =>
  text.trim().length > max
    ? invalid(`Text může mít nejvýše ${max.toLocaleString('cs')} znaků.`)
    : undefined;

interface IngredientRules {
  /** The units offered now. */
  readonly units: () => readonly string[];
  /** Whether a blank row is left out, so that it may stay without a name. */
  readonly mayBeBlank: (allRows: <T>(path: SchemaPath<T>) => T) => boolean;
  readonly nameRequired: string;
}

/** Validation of one row of a form. */
export function ingredientRules<T extends IngredientDraft>(
  path: SchemaPathTree<T>,
  { units, mayBeBlank, nameRequired }: IngredientRules,
): void {
  // The row of any model has at least the fields of a draft.
  const row = path as unknown as SchemaPathTree<IngredientDraft>;
  validate(row.name, ({ value, valueOf }) => {
    const isIgnored = isBlank(valueOf(row)) && mayBeBlank(valueOf);
    return value().trim() || isIgnored ? tooLong(value(), 100) : invalid(nameRequired);
  });
  validate(row.amount, ({ value, valueOf }) => {
    if (!value().trim()) {
      return valueOf(row.unit) ? invalid('K jednotce vyplňte množství.') : undefined;
    }
    return isAmount(value())
      ? undefined
      : invalid('Zadejte číslo větší než 0, nejvýše se 2 desetinnými místy.');
  });
  validate(row.unit, ({ value }) => {
    const unit = value();
    return unit === null || units().includes(unit)
      ? undefined
      : invalid('Tahle jednotka už není v nabídce. Vyberte jinou.');
  });
}
