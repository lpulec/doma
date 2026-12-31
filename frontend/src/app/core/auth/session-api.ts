import { HttpClient, httpResource, HttpResourceRef } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-base-url';
import { components } from '../api/schema';

type Schemas = components['schemas'];
export type CurrentUser = Schemas['CurrentUser'];
export type Membership = Schemas['Membership'];

export const GOOGLE_LOGIN_URL = `${API_BASE_URL}/auth/google`;

@Service()
export class SessionApi {
  private readonly http = inject(HttpClient);

  /** Call from an injection context. */
  authMethods(): HttpResourceRef<Schemas['AuthMethods'] | undefined> {
    return httpResource<Schemas['AuthMethods']>(() => `${API_BASE_URL}/auth/methods`);
  }

  currentUser(): Observable<CurrentUser> {
    return this.http.get<CurrentUser>(`${API_BASE_URL}/me`);
  }

  login(request: Schemas['LoginRequest']): Observable<void> {
    return this.http.post<void>(`${API_BASE_URL}/auth/login`, request);
  }

  logout(): Observable<void> {
    return this.http.post<void>(`${API_BASE_URL}/auth/logout`, null);
  }
}
