import {
  emptyIngredient,
  IngredientDraft,
  isBlank,
  toIngredient,
  toIngredientDraft,
} from '../../../shared/ingredients/ingredient-draft';
import { Difficulty, Recipe, RecipeRequest } from './recipe-api';

/** A recipe as it is being typed. */
export interface RecipeDraft {
  readonly name: string;
  readonly portions: string;
  readonly difficulty: Difficulty | '';
  readonly labels: readonly string[];
  readonly ingredients: readonly IngredientDraft[];
  readonly instructions: string;
  readonly notes: string;
}

export const toDraft = (recipe: Recipe | undefined): RecipeDraft => ({
  name: recipe?.name ?? '',
  portions: recipe ? String(recipe.portions) : '',
  difficulty: recipe?.difficulty ?? '',
  labels: recipe?.labels ?? [],
  ingredients: recipe?.ingredients.map(toIngredientDraft) ?? [emptyIngredient()],
  instructions: recipe?.instructions ?? '',
  notes: recipe?.notes ?? '',
});

/** Expects a valid draft with a chosen difficulty. Blank ingredients are left out. */
export function toRequest(draft: RecipeDraft, difficulty: Difficulty): RecipeRequest {
  const instructions = draft.instructions.trim();
  const notes = draft.notes.trim();
  return {
    name: draft.name.trim(),
    portions: Number(draft.portions),
    difficulty,
    labels: [...draft.labels],
    ingredients: draft.ingredients.filter((row) => !isBlank(row)).map(toIngredient),
    ...(instructions ? { instructions } : {}),
    ...(notes ? { notes } : {}),
  };
}
