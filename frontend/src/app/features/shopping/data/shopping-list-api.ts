import { HttpClient, httpResource, HttpResourceRef } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../../../core/api-base-url';
import { components } from '../../../core/api/schema';
import { Session } from '../../../core/auth/session';

type Schemas = components['schemas'];
export type ShoppingList = Schemas['ShoppingList'];
export type ShoppingListItem = Schemas['ShoppingListItem'];
export type ShoppingListSummary = Schemas['ShoppingListSummary'];
export type ShoppingLists = Schemas['ShoppingLists'];
export type CreateShoppingListRequest = Schemas['CreateShoppingListRequest'];
export type UpdateShoppingListRequest = Schemas['UpdateShoppingListRequest'];

/** Shopping lists of the current household. Call the reads from an injection context. */
@Service()
export class ShoppingListApi {
  private readonly http = inject(HttpClient);
  private readonly session = inject(Session);

  lists(): HttpResourceRef<ShoppingLists | undefined> {
    return httpResource<ShoppingLists>(() => (this.session.householdId() ? this.url() : undefined));
  }

  list(id: () => string): HttpResourceRef<ShoppingList | undefined> {
    return httpResource<ShoppingList>(() =>
      this.session.householdId() ? this.url(id()) : undefined,
    );
  }

  add(request: CreateShoppingListRequest): Observable<ShoppingList> {
    return this.http.post<ShoppingList>(this.url(), request);
  }

  update(id: string, request: UpdateShoppingListRequest): Observable<ShoppingList> {
    return this.http.put<ShoppingList>(this.url(id), request);
  }

  check(listId: string, itemId: string, checked: boolean): Observable<void> {
    return this.http.put<void>(this.url(listId, 'items', itemId, 'checked'), { checked });
  }

  remove(id: string): Observable<void> {
    return this.http.delete<void>(this.url(id));
  }

  private url(...path: string[]): string {
    return [API_BASE_URL, 'households', this.session.householdId(), 'shopping-lists', ...path].join(
      '/',
    );
  }
}
