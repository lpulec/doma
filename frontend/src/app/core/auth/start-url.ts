import { CurrentUser } from './session-api';

/** Where the user continues: sign-in, invitations, a new household, or the application. */
export function startUrl(user: CurrentUser | null): string {
  if (!user) {
    return '/prihlaseni';
  }
  if (user.memberships.length > 0) {
    return '/stravovani/recepty';
  }
  return user.invitations.length > 0 ? '/pozvanka' : '/zalozeni-domacnosti';
}
