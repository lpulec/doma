import { Routes } from '@angular/router';

export const HOUSEHOLD_ROUTES: Routes = [
  {
    path: '',
    title: 'Domácnost',
    loadComponent: () => import('./pages/household-home').then((m) => m.HouseholdHome),
  },
];
