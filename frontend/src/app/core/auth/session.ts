import { computed, inject, Service, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { toProblem } from '../http/problem';
import { CurrentUser, SessionApi } from './session-api';

/** The signed-in user. `undefined` until the first load, `null` when nobody is signed in. */
@Service()
export class Session {
  private readonly api = inject(SessionApi);
  private readonly state = signal<CurrentUser | null | undefined>(undefined);

  readonly user = this.state.asReadonly();
  /** The current household. A user belongs to one at most for now. */
  readonly membership = computed(() => this.state()?.memberships[0]);
  readonly householdId = computed(() => this.membership()?.householdId);
  readonly isAdmin = computed(() => this.membership()?.member.role === 'ADMIN');

  /** Returns the known user, asks the server only for the first time. */
  async load(): Promise<CurrentUser | null> {
    return this.state() ?? (this.state() === null ? null : this.reload());
  }

  async reload(): Promise<CurrentUser | null> {
    try {
      const user = await firstValueFrom(this.api.currentUser());
      this.state.set(user);
      return user;
    } catch (error) {
      if (toProblem(error)?.code !== 'UNAUTHENTICATED') {
        throw error;
      }
      this.state.set(null);
      return null;
    }
  }

  async logout(): Promise<void> {
    await firstValueFrom(this.api.logout());
    this.clear();
  }

  clear(): void {
    this.state.set(null);
  }
}
