import { HttpClient, httpResource, HttpResourceRef } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../../../core/api-base-url';
import { components } from '../../../core/api/schema';
import { Session } from '../../../core/auth/session';
import { RecipeListParams } from './recipe-list-params';

type Schemas = components['schemas'];
export type Difficulty = Schemas['Difficulty'];
export type Ingredient = Schemas['Ingredient'];
export type RatingSummaryData = Schemas['RatingSummary'];
export type Recipe = Schemas['Recipe'];
export type RecipePage = Schemas['RecipePage'];
export type RecipeRating = Schemas['RecipeRating'];
export type RecipeRequest = Schemas['RecipeRequest'];
export type RecipeSummary = Schemas['RecipeSummary'];

/** Recipes of the current household. Call the reads from an injection context. */
@Service()
export class RecipeApi {
  private readonly http = inject(HttpClient);
  private readonly session = inject(Session);

  list(params: () => RecipeListParams): HttpResourceRef<RecipePage | undefined> {
    return httpResource<RecipePage>(() => {
      const { page, size, sort, direction } = params();
      return this.isReady()
        ? { url: this.url('recipes'), params: { page, size, sort, direction } }
        : undefined;
    });
  }

  /** Stays idle without an id. */
  recipe(id: () => string | undefined): HttpResourceRef<Recipe | undefined> {
    return httpResource<Recipe>(() => {
      const recipeId = id();
      return recipeId && this.isReady() ? this.url('recipes', recipeId) : undefined;
    });
  }

  labels(): HttpResourceRef<Schemas['RecipeLabels'] | undefined> {
    return httpResource<Schemas['RecipeLabels']>(() =>
      this.isReady() ? this.url('recipe-labels') : undefined,
    );
  }

  units(): HttpResourceRef<Schemas['IngredientUnits'] | undefined> {
    return httpResource<Schemas['IngredientUnits']>(() => `${API_BASE_URL}/ingredient-units`);
  }

  add(request: RecipeRequest): Observable<Recipe> {
    return this.http.post<Recipe>(this.url('recipes'), request);
  }

  update(id: string, request: RecipeRequest): Observable<Recipe> {
    return this.http.put<Recipe>(this.url('recipes', id), request);
  }

  remove(id: string): Observable<void> {
    return this.http.delete<void>(this.url('recipes', id));
  }

  rate(id: string, stars: number): Observable<RecipeRating> {
    return this.http.put<RecipeRating>(this.url('recipes', id, 'rating'), { stars });
  }

  private isReady(): boolean {
    return this.session.householdId() !== undefined;
  }

  private url(...path: string[]): string {
    return [API_BASE_URL, 'households', this.session.householdId(), ...path].join('/');
  }
}
