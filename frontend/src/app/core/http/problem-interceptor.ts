import { HttpInterceptorFn } from '@angular/common/http';
import { inject, Injector } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { Session } from '../auth/session';
import { isCommonError, problemText, toProblem } from './problem';

/**
 * Handles errors common to all requests. Failed reads only redirect on an expired sign-in,
 * their screens show the error themselves.
 */
export const problemInterceptor: HttpInterceptorFn = (request, next) => {
  const injector = inject(Injector);
  return next(request).pipe(
    tap({
      error: (error: unknown) => {
        const isUserCheck = request.method === 'GET' && request.url.endsWith('/me');
        if (toProblem(error)?.code === 'UNAUTHENTICATED' && !isUserCheck) {
          injector.get(Session).clear();
          void injector.get(Router).navigateByUrl('/prihlaseni');
        }
        if (request.method !== 'GET' && isCommonError(error)) {
          injector.get(MatSnackBar).open(problemText(error), 'Zavřít', { duration: 6000 });
        }
      },
    }),
  );
};
