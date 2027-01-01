// The recipe part of the mock API. Permissions and rules follow docs/changes/recipe/plan-be.md.
import { randomUUID } from 'node:crypto';
import type { components } from '../src/app/core/api/schema.ts';
import type { Household, Member } from './data.ts';
import type { RecipeBook, RecipeBooks, StoredRecipe } from './recipes-data.ts';
import {
  failOn,
  notFound,
  ProblemError,
  text,
  textError,
  type Body,
  type FieldError,
  type Reply,
} from './reply.ts';

type Schemas = components['schemas'];
type Recipe = Schemas['Recipe'];
type RecipeRequest = Schemas['RecipeRequest'];
type Ingredient = Schemas['Ingredient'];

interface User {
  readonly household: Household;
  readonly membership: Member;
  readonly email: string;
}

interface RecipeCall {
  readonly method: string;
  /** The address after the household: `recipes`, `recipes/{id}`, … */
  readonly resource: readonly string[];
  readonly query: URLSearchParams;
  readonly body: Body;
}

export const INGREDIENT_UNITS: readonly string[] = [
  'g',
  'kg',
  'ml',
  'l',
  'ks',
  'lžička',
  'lžíce',
  'hrnek',
  'špetka',
  'balení',
  'stroužek',
];

const DIFFICULTIES: readonly unknown[] = ['LOW', 'MEDIUM', 'HIGH'];
const PAGE_SIZES = ['12', '24', '48'];
const MAX_TEXT = 10_000;
const collator = new Intl.Collator('cs');

const lower = (value: string) => value.toLocaleLowerCase('cs');
const isWithin = (value: unknown, min: number, max: number): value is number =>
  typeof value === 'number' && value >= min && value <= max;

function exactAverage({ ratings }: StoredRecipe): number | undefined {
  const stars = Object.values(ratings);
  return stars.length > 0 ? stars.reduce((sum, value) => sum + value, 0) / stars.length : undefined;
}

function toRatingSummary(recipe: StoredRecipe): Schemas['RatingSummary'] {
  const average = exactAverage(recipe);
  return {
    count: Object.keys(recipe.ratings).length,
    ...(average === undefined ? {} : { average: Math.round(average * 10) / 10 }),
  };
}

function toRating(recipe: StoredRecipe, { email }: User): Schemas['RecipeRating'] {
  const own = recipe.ratings[email];
  return { ...toRatingSummary(recipe), ...(own === undefined ? {} : { own }) };
}

const isEditable = (recipe: StoredRecipe, { membership, email }: User): boolean =>
  membership.role === 'ADMIN' || recipe.authorEmail === email;

function toRecipe(recipe: StoredRecipe, user: User): Recipe {
  const { id, details, authorEmail, createdAt } = recipe;
  const author = user.household.members.find(
    (member) => member.email === authorEmail && member.access === 'ACCEPTED',
  );
  // The name is kept for the time when the author is no longer a member.
  recipe.authorName = author?.name ?? recipe.authorName;
  return {
    id,
    ...details,
    authorName: recipe.authorName,
    createdAt,
    rating: toRating(recipe, user),
    editable: isEditable(recipe, user),
  };
}

function parameter(query: URLSearchParams, name: string, fallback: string, valid: RegExp): string {
  const value = query.get(name) ?? fallback;
  failOn(valid.test(value) ? [] : [{ field: name, code: 'INVALID' }]);
  return value;
}

/** Unrated recipes are last in both directions, equal ones are ordered by their ID. */
function compareBy(sort: string, direction: string) {
  const sign = direction === 'ASC' ? 1 : -1;
  const compare = (a: StoredRecipe, b: StoredRecipe): number => {
    if (sort === 'NAME') {
      return sign * collator.compare(a.details.name, b.details.name);
    }
    if (sort === 'CREATED') {
      return sign * a.createdAt.localeCompare(b.createdAt);
    }
    const [first, second] = [exactAverage(a), exactAverage(b)];
    return first === undefined || second === undefined
      ? Number(first === undefined) - Number(second === undefined)
      : sign * (first - second);
  };
  return (a: StoredRecipe, b: StoredRecipe) => compare(a, b) || a.id.localeCompare(b.id);
}

function listRecipes(book: RecipeBook, query: URLSearchParams): Schemas['RecipePage'] {
  const page = Number(parameter(query, 'page', '0', /^\d{1,6}$/));
  const size = Number(parameter(query, 'size', '12', new RegExp(`^(${PAGE_SIZES.join('|')})$`)));
  const sort = parameter(query, 'sort', 'CREATED', /^(NAME|CREATED|RATING)$/);
  const direction = parameter(query, 'direction', 'DESC', /^(ASC|DESC)$/);
  const items = book.recipes
    .toSorted(compareBy(sort, direction))
    .slice(page * size, (page + 1) * size)
    .map((recipe) => {
      const { name, labels, difficulty, portions } = recipe.details;
      return {
        id: recipe.id,
        name,
        labels,
        difficulty,
        portions,
        rating: toRatingSummary(recipe),
      };
    });
  return { items, page, size, totalItems: book.recipes.length };
}

function parseIngredient(value: unknown, index: number, errors: FieldError[]): Ingredient {
  const source = (typeof value === 'object' && value !== null ? value : {}) as Body;
  const field = `ingredients[${index}]`;
  const name = text(source['name']);
  const unit = text(source['unit']);
  const amount = source['amount'] ?? undefined;
  errors.push(...textError(`${field}.name`, name));
  if (amount === undefined) {
    if (unit) {
      errors.push({ field: `${field}.amount`, code: 'REQUIRED' });
    }
  } else if (!isWithin(amount, 0.01, 999_999.99) || Number(amount.toFixed(2)) !== amount) {
    errors.push({ field: `${field}.amount`, code: 'INVALID' });
  }
  if (unit && !INGREDIENT_UNITS.includes(unit)) {
    errors.push({ field: `${field}.unit`, code: 'INVALID' });
  }
  return {
    name,
    ...(amount === undefined ? {} : { amount: amount as number }),
    ...(unit ? { unit } : {}),
  };
}

/** The stored spelling of a label wins, a label repeated in another letter case is dropped. */
function toStoredLabels(book: RecipeBook, labels: readonly string[]): string[] {
  const stored = new Map(book.labels.map((label) => [lower(label), label]));
  const unique = new Map(
    labels.map((label) => [lower(label), stored.get(lower(label)) ?? label] as const).toReversed(),
  );
  return [...unique.values()].toReversed();
}

function parseRecipe(body: Body): RecipeRequest {
  const errors: FieldError[] = [];
  const name = text(body['name']);
  const { portions, difficulty } = body;
  const instructions = text(body['instructions']);
  const notes = text(body['notes']);
  errors.push(...textError('name', name));
  if (portions === undefined || portions === null) {
    errors.push({ field: 'portions', code: 'REQUIRED' });
  } else if (!Number.isInteger(portions) || !isWithin(portions, 1, 100)) {
    errors.push({ field: 'portions', code: 'INVALID' });
  }
  if (!DIFFICULTIES.includes(difficulty)) {
    errors.push({ field: 'difficulty', code: difficulty ? 'INVALID' : 'REQUIRED' });
  }
  const labels = Array.isArray(body['labels']) ? body['labels'].map(text) : [];
  if (labels.length > 20) {
    errors.push({ field: 'labels', code: 'INVALID' });
  }
  labels.forEach((label, index) => errors.push(...textError(`labels[${index}]`, label, 30)));
  const rows: unknown[] = Array.isArray(body['ingredients']) ? body['ingredients'] : [];
  if (rows.length === 0 || rows.length > 100) {
    errors.push({ field: 'ingredients', code: rows.length === 0 ? 'REQUIRED' : 'INVALID' });
  }
  const ingredients = rows.map((row, index) => parseIngredient(row, index, errors));
  for (const [field, value] of Object.entries({ instructions, notes })) {
    if (value.length > MAX_TEXT) {
      errors.push({ field, code: 'TOO_LONG' });
    }
  }
  failOn(errors);
  return {
    name,
    portions: portions as number,
    difficulty: difficulty as RecipeRequest['difficulty'],
    labels,
    ingredients,
    ...(instructions ? { instructions } : {}),
    ...(notes ? { notes } : {}),
  };
}

/** Stores new labels of the household together with the recipe. */
function toDetails(book: RecipeBook, body: Body): RecipeRequest {
  const request = parseRecipe(body);
  const labels = toStoredLabels(book, request.labels);
  book.labels.push(...labels.filter((label) => !book.labels.includes(label)));
  return { ...request, labels };
}

function addRecipe(book: RecipeBook, user: User, body: Body): Reply {
  const recipe: StoredRecipe = {
    id: randomUUID(),
    details: toDetails(book, body),
    authorEmail: user.email,
    authorName: user.membership.name,
    createdAt: new Date().toISOString(),
    ratings: {},
  };
  book.recipes.push(recipe);
  return { status: 201, body: toRecipe(recipe, user) };
}

function rateRecipe(recipe: StoredRecipe, user: User, { stars }: Body): Reply {
  if (!Number.isInteger(stars) || !isWithin(stars, 1, 5)) {
    failOn([{ field: 'stars', code: stars === undefined ? 'REQUIRED' : 'INVALID' }]);
  }
  recipe.ratings[user.email] = stars as number;
  return { status: 200, body: toRating(recipe, user) };
}

function handleRecipe(book: RecipeBook, user: User, call: RecipeCall): Reply {
  const [, id, action, ...rest] = call.resource;
  const recipe = book.recipes.find((candidate) => candidate.id === id);
  if (!recipe || rest.length > 0) {
    throw notFound();
  }
  if (action === 'rating' && call.method === 'PUT') {
    return rateRecipe(recipe, user, call.body);
  }
  if (action === undefined && call.method === 'GET') {
    return { status: 200, body: toRecipe(recipe, user) };
  }
  if (action !== undefined || !['PUT', 'DELETE'].includes(call.method)) {
    throw notFound();
  }
  if (!isEditable(recipe, user)) {
    throw new ProblemError(403, 'FORBIDDEN');
  }
  if (call.method === 'DELETE') {
    book.recipes.splice(book.recipes.indexOf(recipe), 1);
    return { status: 204 };
  }
  recipe.details = toDetails(book, call.body);
  return { status: 200, body: toRecipe(recipe, user) };
}

export function handleRecipes(books: RecipeBooks, user: User, call: RecipeCall): Reply {
  const book = books[user.household.id] ?? { recipes: [], labels: [] };
  books[user.household.id] = book;
  const [collection, id] = call.resource;
  if (id !== undefined) {
    if (collection !== 'recipes') {
      throw notFound();
    }
    return handleRecipe(book, user, call);
  }
  if (call.method === 'GET') {
    return collection === 'recipes'
      ? { status: 200, body: listRecipes(book, call.query) }
      : { status: 200, body: { labels: book.labels.toSorted(collator.compare) } };
  }
  if (collection !== 'recipes' || call.method !== 'POST') {
    throw notFound();
  }
  return addRecipe(book, user, call.body);
}
