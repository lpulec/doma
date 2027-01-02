import { CanDeactivateFn, Routes } from '@angular/router';

interface LeavablePage {
  canLeave(): boolean | Promise<boolean>;
}

/** Runs also when only the ID in the address changes, so another list is not opened silently. */
const askBeforeLeaving: CanDeactivateFn<LeavablePage> = (page) => page.canLeave();

export const SHOPPING_ROUTES: Routes = [
  {
    path: '',
    title: 'Nákupní seznamy',
    loadComponent: () => import('./pages/shopping-home').then((m) => m.ShoppingHome),
    children: [
      {
        path: 'novy',
        title: 'Nový nákupní seznam',
        canDeactivate: [askBeforeLeaving],
        loadComponent: () =>
          import('./pages/shopping-list-create').then((m) => m.ShoppingListCreate),
      },
      {
        path: ':shoppingListId',
        title: 'Nákupní seznam',
        canDeactivate: [askBeforeLeaving],
        loadComponent: () =>
          import('./pages/shopping-list-detail').then((m) => m.ShoppingListDetail),
      },
    ],
  },
];
