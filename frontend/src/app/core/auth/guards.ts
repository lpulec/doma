import { inject } from '@angular/core';
import { CanActivateFn, RedirectCommand, Router } from '@angular/router';
import { CurrentUser } from './session-api';
import { Session } from './session';
import { startUrl } from './start-url';

/** Lets the user in when the condition holds, otherwise sends them where they belong. */
const allowWhen =
  (condition: (user: CurrentUser | null) => boolean): CanActivateFn =>
  async () => {
    const session = inject(Session);
    const router = inject(Router);
    try {
      const user = await session.load();
      return condition(user) || router.parseUrl(startUrl(user));
    } catch {
      // Keep the address, so that a retry returns to the requested page.
      return new RedirectCommand(router.parseUrl('/nedostupne'), { skipLocationChange: true });
    }
  };

const hasHousehold = (user: CurrentUser | null) => !!user && user.memberships.length > 0;

export const guestGuard = allowWhen((user) => user === null);

export const householdGuard = allowWhen(hasHousehold);

export const noHouseholdGuard = allowWhen((user) => !!user && !hasHousehold(user));

export const invitationGuard = allowWhen(
  (user) => !!user && !hasHousehold(user) && user.invitations.length > 0,
);
