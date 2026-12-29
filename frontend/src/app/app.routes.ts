import { Routes } from '@angular/router';
import { Shell } from './core/layout/shell';

export const routes: Routes = [
  {
    path: '',
    component: Shell,
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'vareni' },
      {
        path: 'vareni',
        loadChildren: () =>
          import('./features/cooking/cooking.routes').then((m) => m.COOKING_ROUTES),
      },
    ],
  },
];
