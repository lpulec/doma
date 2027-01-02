import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { API_BASE_URL } from '../../../core/api-base-url';
import { components } from '../../../core/api/schema';
import { Session } from '../../../core/auth/session';

type Schemas = components['schemas'];

const DAY = new Intl.DateTimeFormat('cs', { day: 'numeric', month: 'long' });

/** A single chosen recipe or plan gives the list its name, more of them the date. */
export const offeredName = (names: readonly string[], today = new Date()): string =>
  names.length === 1 ? names[0] : `Nákup ${DAY.format(today)}`;

@Service()
export class CreateShoppingList {
  private readonly http = inject(HttpClient);
  private readonly session = inject(Session);

  fromRecipes(request: Schemas['ShoppingListFromRecipesRequest']): Promise<unknown> {
    return firstValueFrom(this.http.post(this.url('from-recipes'), request));
  }

  fromMealPlans(request: Schemas['ShoppingListFromMealPlansRequest']): Promise<unknown> {
    return firstValueFrom(this.http.post(this.url('from-meal-plans'), request));
  }

  private url(source: string): string {
    return `${API_BASE_URL}/households/${this.session.householdId()}/shopping-lists/${source}`;
  }
}
