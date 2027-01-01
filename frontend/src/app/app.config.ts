import { registerLocaleData } from '@angular/common';
import { provideHttpClient, withFetch, withInterceptors } from '@angular/common/http';
import localeCs from '@angular/common/locales/cs';
import {
  ApplicationConfig,
  inject,
  LOCALE_ID,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import {
  isActive,
  provideRouter,
  Router,
  withComponentInputBinding,
  withInMemoryScrolling,
  withViewTransitions,
} from '@angular/router';
import { routes } from './app.routes';
import { problemInterceptor } from './core/http/problem-interceptor';

registerLocaleData(localeCs);

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(
      routes,
      withComponentInputBinding(),
      withInMemoryScrolling({ scrollPositionRestoration: 'enabled' }),
      withViewTransitions({
        skipInitialTransition: true,
        onViewTransitionCreated: ({ transition }) => {
          // The page ignores clicks during the transition, which is in the way of e.g. fast paging.
          const target = inject(Router).currentNavigation()?.finalUrl;
          const isSamePage =
            target &&
            isActive(target, inject(Router), { paths: 'exact', queryParams: 'ignored' })();
          if (isSamePage || matchMedia('(prefers-reduced-motion: reduce)').matches) {
            transition.skipTransition();
          }
        },
      }),
    ),
    provideHttpClient(withFetch(), withInterceptors([problemInterceptor])),
    { provide: LOCALE_ID, useValue: 'cs' },
  ],
};
