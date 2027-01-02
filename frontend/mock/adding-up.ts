// Adding up ingredients, as decided in docs/changes/shopping-list/plan-be-technical-decisions.md.
import type { components } from '../src/app/core/api/schema.ts';

type Ingredient = components['schemas']['Ingredient'];

/** Units which convert exactly, with the size in the smaller one. */
const CONVERTIBLE: Record<string, readonly [base: string, factor: number]> = {
  g: ['g', 1],
  kg: ['g', 1000],
  ml: ['ml', 1],
  l: ['ml', 1000],
};
const LARGER: Record<string, string> = { g: 'kg', ml: 'l' };

interface Group {
  readonly name: string;
  readonly unit?: string;
  /** In hundredths of the unit, so that nothing is rounded. */
  total?: number;
}

function write({ name, unit, total }: Group): Ingredient {
  if (total === undefined) {
    return { name };
  }
  const larger = unit ? LARGER[unit] : undefined;
  if (larger && total >= 100_000 && total % 1000 === 0) {
    return { name, amount: total / 100_000, unit: larger };
  }
  return { name, amount: total / 100, ...(unit ? { unit } : {}) };
}

export function addUp(ingredients: readonly Ingredient[]): Ingredient[] {
  const groups = new Map<string, Group>();
  for (const { name, amount, unit } of ingredients) {
    const [base, factor] = (unit ? CONVERTIBLE[unit] : undefined) ?? [unit, 1];
    const kind = amount === undefined ? 'none' : `amount:${base ?? ''}`;
    const key = `${name.trim().toLocaleLowerCase('cs')}|${kind}`;
    const group = groups.get(key) ?? { name: name.trim(), ...(base ? { unit: base } : {}) };
    if (amount !== undefined) {
      group.total = (group.total ?? 0) + Math.round(amount * 100) * factor;
    }
    groups.set(key, group);
  }
  return [...groups.values()].map(write);
}
