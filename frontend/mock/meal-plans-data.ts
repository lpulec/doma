export interface StoredMealPlan {
  readonly id: string;
  name: string;
  /** In the order of the plan. A deleted recipe is left out when reading. */
  recipeIds: string[];
  readonly authorEmail: string;
  authorName: string;
  readonly createdAt: string;
}

/** Meal plans by the ID of the household, the newest first. */
export type MealPlanBooks = Record<string, StoredMealPlan[]>;

const NOVAKOVI = '6f1f0c3e-8f0b-4a53-9d0f-0c8f5d3f1a01';
const PETRA = { authorEmail: 'spravce@example.com', authorName: 'Petra Nováková' };
const TOMAS = { authorEmail: 'clen@example.com', authorName: 'Tomáš Novák' };

const id = (order: number) => `d5e3f9a1-4444-4c1e-9a10-${String(order).padStart(12, '0')}`;
/** The recipe by its place in the seeds of recipes, from 1. */
const recipe = (order: number) => `c4d2e8f0-3333-4c1e-9a10-${String(order).padStart(12, '0')}`;

const PLANS: readonly StoredMealPlan[] = [
  {
    id: id(1),
    name: 'Víkend u babičky',
    recipeIds: [1, 2].map(recipe),
    ...PETRA,
    createdAt: '2027-01-01T18:00:00Z',
  },
  {
    id: id(2),
    name: 'Pracovní týden',
    recipeIds: [2, 3, 6, 9, 10, 11, 12, 16].map(recipe),
    ...TOMAS,
    createdAt: '2026-12-29T07:15:00Z',
  },
  {
    id: id(3),
    name: 'Oslava narozenin',
    recipeIds: [],
    ...PETRA,
    createdAt: '2026-12-10T12:00:00Z',
  },
];

export const createMealPlanBooks = (): MealPlanBooks => ({
  [NOVAKOVI]: structuredClone(PLANS) as StoredMealPlan[],
});
