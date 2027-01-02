// The shopping list part of the mock API.
import { randomUUID } from 'node:crypto';
import type { components } from '../src/app/core/api/schema.ts';
import { addUp } from './adding-up.ts';
import { currentName, type User } from './data.ts';
import type { StoredMealPlan } from './meal-plans-data.ts';
import { parseIds, recipesOf } from './meal-plans.ts';
import type { RecipeBook } from './recipes-data.ts';
import { parseIngredient } from './recipes.ts';
import {
  conflict,
  failOn,
  notFound,
  text,
  textError,
  type Body,
  type FieldError,
  type Reply,
} from './reply.ts';
import type { ShoppingListBooks, StoredItem, StoredShoppingList } from './shopping-lists-data.ts';

type Schemas = components['schemas'];
type Ingredient = Schemas['Ingredient'];
type ItemRequest = Schemas['ShoppingListItemRequest'];

const MAX_ITEMS = 500;
const MAX_AMOUNT = 999_999.99;

function toSummary(list: StoredShoppingList, user: User): Schemas['ShoppingListSummary'] {
  list.authorName = currentName(user.household, list.authorEmail, list.authorName);
  if (list.updatedByEmail) {
    list.updatedByName = currentName(user.household, list.updatedByEmail, list.updatedByName ?? '');
  }
  const { id, name, authorName, createdAt, updatedByName } = list;
  return { id, name, authorName, createdAt, ...(updatedByName ? { updatedByName } : {}) };
}

const toShoppingList = (list: StoredShoppingList, user: User): Schemas['ShoppingList'] => ({
  ...toSummary(list, user),
  items: list.items,
  version: list.version,
});

function parseName(body: Body): string {
  const name = text(body['name']);
  failOn(textError('name', name));
  return name;
}

function parseItems(body: Body, min: number): ItemRequest[] {
  const errors: FieldError[] = [];
  const name = text(body['name']);
  errors.push(...textError('name', name));
  const rows: unknown[] = Array.isArray(body['items']) ? body['items'] : [];
  if (rows.length < min || rows.length > MAX_ITEMS) {
    errors.push({ field: 'items', code: rows.length < min ? 'REQUIRED' : 'INVALID' });
  }
  const items = rows.map((row, index) => {
    const ingredient = parseIngredient(row, `items[${index}]`, errors);
    const id = text((row as Body | null)?.['id']);
    return { ...ingredient, ...(id ? { id } : {}) };
  });
  failOn(errors);
  return items;
}

const toItem = (ingredient: Ingredient): StoredItem => ({
  id: randomUUID(),
  ...ingredient,
  checked: false,
});

function addList(
  lists: StoredShoppingList[],
  user: User,
  name: string,
  items: readonly Ingredient[],
): Reply {
  const list: StoredShoppingList = {
    id: randomUUID(),
    name,
    items: items.map(toItem),
    version: 0,
    authorEmail: user.email,
    authorName: user.membership.name,
    createdAt: new Date().toISOString(),
  };
  lists.unshift(list);
  return { status: 201, body: toShoppingList(list, user) };
}

function addFromRecipes(
  lists: StoredShoppingList[],
  user: User,
  name: string,
  recipeIds: readonly string[],
  recipes: RecipeBook,
  field: string,
): Reply {
  const ingredients = recipeIds.flatMap(
    (id) => recipes.recipes.find((recipe) => recipe.id === id)?.details.ingredients ?? [],
  );
  const items = addUp(ingredients);
  const isTooLarge =
    items.length > MAX_ITEMS || items.some(({ amount = 0 }) => amount > MAX_AMOUNT);
  failOn(isTooLarge ? [{ field, code: 'INVALID' }] : []);
  return addList(lists, user, name, items);
}

function create(
  lists: StoredShoppingList[],
  user: User,
  source: string | undefined,
  body: Body,
  recipes: RecipeBook,
  plans: readonly StoredMealPlan[],
): Reply {
  if (source === undefined) {
    const items = parseItems(body, 1);
    return addList(lists, user, text(body['name']), items);
  }
  const name = parseName(body);
  if (source === 'from-recipes') {
    const ids = parseIds(body['recipeIds'], 'recipeIds', 50, (id) =>
      recipes.recipes.some((recipe) => recipe.id === id),
    );
    return addFromRecipes(lists, user, name, [...new Set(ids)], recipes, 'recipeIds');
  }
  const recipesIn = (id: string) => {
    const plan = plans.find((candidate) => candidate.id === id);
    return plan ? recipesOf(plan, recipes).map((recipe) => recipe.id) : [];
  };
  const ids = parseIds(body['mealPlanIds'], 'mealPlanIds', 10, (id) => recipesIn(id).length > 0);
  const recipeIds = [...new Set(ids)].flatMap(recipesIn);
  return addFromRecipes(lists, user, name, recipeIds, recipes, 'mealPlanIds');
}

const content = ({ name, items }: { name: string; items: readonly ItemRequest[] }) =>
  JSON.stringify([name, items.map(({ id, name, amount, unit }) => [id, name, amount, unit])]);

function update(list: StoredShoppingList, user: User, body: Body): Reply {
  const items = parseItems(body, 0);
  const name = text(body['name']);
  if (body['version'] !== list.version) {
    throw conflict('CONCURRENT_CHANGE');
  }
  const stored = new Map(list.items.map((item) => [item.id, item]));
  const used = new Set<string>();
  items.forEach(({ id }, index) => {
    if (id !== undefined) {
      failOn(
        !stored.has(id) || used.has(id) ? [{ field: `items[${index}].id`, code: 'INVALID' }] : [],
      );
      used.add(id);
    }
  });
  if (content({ name, items }) !== content(list)) {
    list.name = name;
    list.items = items.map(({ id, ...ingredient }) =>
      id === undefined
        ? toItem(ingredient)
        : { id, ...ingredient, checked: stored.get(id)?.checked ?? false },
    );
    list.version++;
    list.updatedByEmail = user.email;
    list.updatedByName = user.membership.name;
  }
  return { status: 200, body: toShoppingList(list, user) };
}

function check(list: StoredShoppingList, itemId: string, { checked }: Body): Reply {
  if (typeof checked !== 'boolean') {
    failOn([{ field: 'checked', code: 'REQUIRED' }]);
  }
  const item = list.items.find((candidate) => candidate.id === itemId);
  if (!item) {
    throw notFound();
  }
  item.checked = checked as boolean;
  return { status: 204 };
}

export function handleShoppingLists(
  books: ShoppingListBooks,
  sources: { recipes: RecipeBook; plans: readonly StoredMealPlan[] },
  user: User,
  method: string,
  resource: readonly string[],
  body: Body,
): Reply {
  const lists = (books[user.household.id] ??= []);
  const [, id, part, itemId, action, ...rest] = resource;
  if (method === 'GET' && id === undefined) {
    return { status: 200, body: { items: lists.map((list) => toSummary(list, user)) } };
  }
  const isSource = id === 'from-recipes' || id === 'from-meal-plans';
  if (method === 'POST' && (id === undefined || isSource) && part === undefined) {
    return create(lists, user, id, body, sources.recipes, sources.plans);
  }
  const list = lists.find((candidate) => candidate.id === id);
  if (!list || rest.length > 0) {
    throw notFound();
  }
  if (method === 'PUT' && part === 'items' && itemId && action === 'checked') {
    return check(list, itemId, body);
  }
  if (part !== undefined) {
    throw notFound();
  }
  if (method === 'GET') {
    return { status: 200, body: toShoppingList(list, user) };
  }
  if (method === 'PUT') {
    return update(list, user, body);
  }
  if (method !== 'DELETE') {
    throw notFound();
  }
  lists.splice(lists.indexOf(list), 1);
  return { status: 204 };
}
