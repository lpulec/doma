import { Routes } from '@angular/router';
import { guestGuard, householdGuard, invitationGuard, noHouseholdGuard } from './core/auth/guards';

export const routes: Routes = [
  {
    path: 'prihlaseni',
    title: 'Přihlášení',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/login/pages/login').then((m) => m.Login),
  },
  {
    path: 'nedostupne',
    title: 'Doma',
    loadComponent: () => import('./core/layout/unavailable').then((m) => m.Unavailable),
  },
  {
    path: '',
    pathMatch: 'full',
    redirectTo: 'stravovani/recepty',
  },
  {
    path: 'pozvanka',
    title: 'Pozvánka',
    canActivate: [invitationGuard],
    loadComponent: () => import('./core/layout/onboarding-layout').then((m) => m.OnboardingLayout),
    children: [
      {
        path: '',
        loadComponent: () =>
          import('./features/household/pages/invitations').then((m) => m.Invitations),
      },
    ],
  },
  {
    path: 'zalozeni-domacnosti',
    title: 'Založení domácnosti',
    canActivate: [noHouseholdGuard],
    loadComponent: () => import('./core/layout/onboarding-layout').then((m) => m.OnboardingLayout),
    children: [
      {
        path: '',
        loadComponent: () =>
          import('./features/household/pages/create-household').then((m) => m.CreateHousehold),
      },
    ],
  },
  {
    path: '',
    canActivate: [householdGuard],
    loadComponent: () => import('./core/layout/shell').then((m) => m.Shell),
    children: [
      {
        path: 'stravovani',
        loadChildren: () => import('./features/meals/meals.routes').then((m) => m.MEALS_ROUTES),
      },
      {
        path: 'nakupni-seznamy',
        loadChildren: () =>
          import('./features/shopping/shopping.routes').then((m) => m.SHOPPING_ROUTES),
      },
      {
        path: 'domacnost',
        loadChildren: () =>
          import('./features/household/household.routes').then((m) => m.HOUSEHOLD_ROUTES),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
