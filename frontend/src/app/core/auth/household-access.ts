import { HttpErrorResponse } from '@angular/common/http';
import { effect, inject } from '@angular/core';
import { Router } from '@angular/router';
import { Session } from './session';
import { startUrl } from './start-url';

/**
 * Leaves the page when reading household data ends with 404 because someone else has removed the
 * user from the household in the meantime. Call from an injection context.
 */
export function leaveWhenHouseholdIsLost(error: () => unknown): void {
  const session = inject(Session);
  const router = inject(Router);
  const leave = async (): Promise<void> => {
    try {
      const user = await session.reload();
      if (!user?.memberships.length) {
        await router.navigateByUrl(startUrl(user));
      }
    } catch {
      // The screen already shows the failed load with a retry.
    }
  };
  effect(() => {
    const failure = error();
    if (failure instanceof HttpErrorResponse && failure.status === 404) {
      void leave();
    }
  });
}
