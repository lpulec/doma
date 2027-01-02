// The meal plan part of the mock API.
import { randomUUID } from 'node:crypto';
import type { components } from '../src/app/core/api/schema.ts';
import { currentName, type User } from './data.ts';
import type { MealPlanBooks, StoredMealPlan } from './meal-plans-data.ts';
import type { RecipeBook } from './recipes-data.ts';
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

const MAX_RECIPES = 50;

const isEditable = (plan: StoredMealPlan, { membership, email }: User): boolean =>
  membership.role === 'ADMIN' || plan.authorEmail === email;

/** Recipes of the plan which still exist, with their current names. */
export const recipesOf = (plan: StoredMealPlan, recipes: RecipeBook) =>
  plan.recipeIds.flatMap((id) => {
    const recipe = recipes.recipes.find((candidate) => candidate.id === id);
    return recipe ? [{ id, name: recipe.details.name }] : [];
  });

function toMealPlan(plan: StoredMealPlan, user: User, recipes: RecipeBook): Schemas['MealPlan'] {
  plan.authorName = currentName(user.household, plan.authorEmail, plan.authorName);
  return {
    id: plan.id,
    name: plan.name,
    recipes: recipesOf(plan, recipes),
    authorName: plan.authorName,
    createdAt: plan.createdAt,
    editable: isEditable(plan, user),
  };
}

/** The IDs sent, each reported with its index when it is not a text the check accepts. */
export function parseIds(
  value: unknown,
  field: string,
  max: number,
  exists: (id: string) => boolean,
): string[] {
  const ids = Array.isArray(value) ? value.map(text) : [];
  failOn(
    ids.length === 0 || ids.length > max
      ? [{ field, code: ids.length === 0 ? 'REQUIRED' : 'INVALID' }]
      : [],
  );
  const missing = ids.findIndex((id) => !exists(id));
  failOn(missing < 0 ? [] : [{ field: `${field}[${missing}]`, code: 'INVALID' }]);
  return ids;
}

function parsePlan(body: Body, recipes: RecipeBook): Schemas['MealPlanRequest'] {
  const name = text(body['name']);
  const errors: FieldError[] = textError('name', name);
  failOn(errors);
  const recipeIds = parseIds(body['recipeIds'], 'recipeIds', MAX_RECIPES, (id) =>
    recipes.recipes.some((recipe) => recipe.id === id),
  );
  return { name, recipeIds: [...new Set(recipeIds)] };
}

export function handleMealPlans(
  books: MealPlanBooks,
  recipes: RecipeBook,
  user: User,
  method: string,
  resource: readonly string[],
  body: Body,
): Reply {
  const plans = (books[user.household.id] ??= []);
  const [, id, ...rest] = resource;
  if (id === undefined) {
    if (method === 'GET') {
      const items = plans.map((plan) => toMealPlan(plan, user, recipes));
      return { status: 200, body: { items } };
    }
    if (method !== 'POST') {
      throw notFound();
    }
    const plan: StoredMealPlan = {
      id: randomUUID(),
      ...parsePlan(body, recipes),
      authorEmail: user.email,
      authorName: user.membership.name,
      createdAt: new Date().toISOString(),
    };
    plans.unshift(plan);
    return { status: 201, body: toMealPlan(plan, user, recipes) };
  }
  const plan = plans.find((candidate) => candidate.id === id);
  if (!plan || rest.length > 0 || !['GET', 'PUT', 'DELETE'].includes(method)) {
    throw notFound();
  }
  if (method === 'GET') {
    return { status: 200, body: toMealPlan(plan, user, recipes) };
  }
  if (!isEditable(plan, user)) {
    throw new ProblemError(403, 'FORBIDDEN');
  }
  if (method === 'DELETE') {
    plans.splice(plans.indexOf(plan), 1);
    return { status: 204 };
  }
  Object.assign(plan, parsePlan(body, recipes));
  return { status: 200, body: toMealPlan(plan, user, recipes) };
}
