import { HttpClient, httpResource, HttpResourceRef } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../../../core/api-base-url';
import { components } from '../../../core/api/schema';

type Schemas = components['schemas'];
export type Household = Schemas['Household'];
export type Member = Schemas['Member'];
export type MemberRequest = Schemas['MemberRequest'];

@Service()
export class HouseholdApi {
  private readonly http = inject(HttpClient);

  /** Call from an injection context. Stays idle without an id. */
  household(id: () => string | undefined): HttpResourceRef<Household | undefined> {
    return httpResource<Household>(() => {
      const householdId = id();
      return householdId ? `${API_BASE_URL}/households/${householdId}` : undefined;
    });
  }

  create(request: Schemas['CreateHouseholdRequest']): Observable<Household> {
    return this.http.post<Household>(`${API_BASE_URL}/households`, request);
  }

  addMember(householdId: string, request: MemberRequest): Observable<Member> {
    return this.http.post<Member>(`${API_BASE_URL}/households/${householdId}/members`, request);
  }

  updateMember(householdId: string, id: string, request: MemberRequest): Observable<Member> {
    return this.http.put<Member>(
      `${API_BASE_URL}/households/${householdId}/members/${id}`,
      request,
    );
  }

  removeMember(householdId: string, id: string): Observable<void> {
    return this.http.delete<void>(`${API_BASE_URL}/households/${householdId}/members/${id}`);
  }

  acceptInvitation(id: string): Observable<Schemas['Membership']> {
    return this.http.post<Schemas['Membership']>(`${API_BASE_URL}/invitations/${id}/accept`, null);
  }

  declineInvitation(id: string): Observable<void> {
    return this.http.post<void>(`${API_BASE_URL}/invitations/${id}/decline`, null);
  }
}
