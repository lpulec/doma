import { Routes } from '@angular/router';

export const COOKING_ROUTES: Routes = [
  {
    path: '',
    title: 'Vaření',
    loadComponent: () => import('./pages/cooking-home').then((m) => m.CookingHome),
  },
];
