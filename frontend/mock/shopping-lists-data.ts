export interface StoredItem {
  readonly id: string;
  name: string;
  amount?: number;
  unit?: string;
  checked: boolean;
}

export interface StoredShoppingList {
  readonly id: string;
  name: string;
  items: StoredItem[];
  version: number;
  readonly authorEmail: string;
  authorName: string;
  readonly createdAt: string;
  updatedByEmail?: string;
  updatedByName?: string;
}

/** Shopping lists by the ID of the household, the newest first. */
export type ShoppingListBooks = Record<string, StoredShoppingList[]>;

const NOVAKOVI = '6f1f0c3e-8f0b-4a53-9d0f-0c8f5d3f1a01';
const PETRA = { email: 'spravce@example.com', name: 'Petra Nováková' };
const TOMAS = { email: 'clen@example.com', name: 'Tomáš Novák' };
/** No longer a member of the household. */
const MARIE = { email: 'marie@example.com', name: 'Marie Nováková' };

type Person = typeof PETRA;
type Seed = readonly [
  name: string,
  createdAt: string,
  author: Person,
  /** `name|amount|unit|checked`, everything but the name may be missing. */
  items: readonly string[],
  updatedBy?: Person,
];

const SEEDS: readonly Seed[] = [
  [
    'Nákup na víkend',
    '2027-01-02T08:00:00Z',
    PETRA,
    [
      'Brambory|1.5|kg',
      'Mléko|1|l|x',
      'Mrkev|4|ks',
      'Cibule|3|ks',
      'Hladká mouka|650|g',
      'Vejce|10|ks|x',
      'Petržel|2|ks',
      'Sůl',
      'Toaletní papír|1|balení',
      'Máslo|250|g|x',
    ],
    TOMAS,
  ],
  [
    'Drogerie',
    '2026-12-30T16:00:00Z',
    PETRA,
    ['Prací gel|1|balení', 'Zubní pasta|2|ks', 'Houbičky'],
  ],
  [
    'Silvestr',
    '2026-12-28T11:00:00Z',
    TOMAS,
    ['Chlebíčky|20|ks|x', 'Brambůrky|3|balení|x', 'Šampaňské|2|ks|x'],
    PETRA,
  ],
  [
    'Všechno na velkou rodinnou oslavu dědečkových osmdesátin v sobotu odpoledne',
    '2026-12-20T09:00:00Z',
    TOMAS,
    ['Dortové svíčky', 'Minerálka|12|l', 'Ubrousky|2|balení'],
  ],
  [
    'Vánoční pečení',
    '2026-12-12T15:00:00Z',
    MARIE,
    ['Hladká mouka|1|kg', 'Máslo|500|g|x', 'Moučkový cukr|400|g', 'Vanilkový cukr|3|balení'],
  ],
];

const id = (prefix: string, order: number) =>
  `${prefix}-4c1e-9a10-${String(order).padStart(12, '0')}`;

function toStored([name, createdAt, author, items, updatedBy]: Seed, index: number) {
  return {
    id: id('e6f4a0b2-5555', index + 1),
    name,
    items: items.map((source, order): StoredItem => {
      const [itemName, amount, unit, checked] = source.split('|');
      return {
        id: id('f7a5b1c3-6666', (index + 1) * 1000 + order),
        name: itemName,
        ...(amount ? { amount: Number(amount) } : {}),
        ...(unit ? { unit } : {}),
        checked: checked === 'x',
      };
    }),
    version: updatedBy ? 1 : 0,
    authorEmail: author.email,
    authorName: author.name,
    createdAt,
    ...(updatedBy ? { updatedByEmail: updatedBy.email, updatedByName: updatedBy.name } : {}),
  };
}

export const createShoppingListBooks = (): ShoppingListBooks => ({
  [NOVAKOVI]: SEEDS.map(toStored),
});
