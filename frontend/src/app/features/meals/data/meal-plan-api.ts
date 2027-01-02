import { HttpClient, httpResource, HttpResourceRef } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../../../core/api-base-url';
import { components } from '../../../core/api/schema';
import { Session } from '../../../core/auth/session';

type Schemas = components['schemas'];
export type MealPlan = Schemas['MealPlan'];
export type MealPlanRecipe = Schemas['MealPlanRecipe'];
export type MealPlanRequest = Schemas['MealPlanRequest'];

/** Meal plans of the current household. Call the reads from an injection context. */
@Service()
export class MealPlanApi {
  private readonly http = inject(HttpClient);
  private readonly session = inject(Session);

  list(): HttpResourceRef<Schemas['MealPlans'] | undefined> {
    return httpResource<Schemas['MealPlans']>(() =>
      this.session.householdId() ? this.url() : undefined,
    );
  }

  /** Stays idle without an id. */
  plan(id: () => string | undefined): HttpResourceRef<MealPlan | undefined> {
    return httpResource<MealPlan>(() => {
      const planId = id();
      return planId && this.session.householdId() ? this.url(planId) : undefined;
    });
  }

  add(request: MealPlanRequest): Observable<MealPlan> {
    return this.http.post<MealPlan>(this.url(), request);
  }

  update(id: string, request: MealPlanRequest): Observable<MealPlan> {
    return this.http.put<MealPlan>(this.url(id), request);
  }

  remove(id: string): Observable<void> {
    return this.http.delete<void>(this.url(id));
  }

  private url(...path: string[]): string {
    return [API_BASE_URL, 'households', this.session.householdId(), 'meal-plans', ...path].join(
      '/',
    );
  }
}
