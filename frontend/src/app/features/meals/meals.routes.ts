import { Routes } from '@angular/router';

export const MEALS_ROUTES: Routes = [
  {
    path: 'recepty/novy',
    title: 'Nový recept',
    loadComponent: () => import('./pages/recipe-edit').then((m) => m.RecipeEdit),
  },
  {
    path: 'recepty/:recipeId',
    title: 'Recept',
    loadComponent: () => import('./pages/recipe-detail').then((m) => m.RecipeDetail),
  },
  {
    path: 'recepty/:recipeId/upravit',
    title: 'Upravit recept',
    loadComponent: () => import('./pages/recipe-edit').then((m) => m.RecipeEdit),
  },
  {
    path: '',
    title: 'Stravování',
    loadComponent: () => import('./pages/meals-home').then((m) => m.MealsHome),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'recepty' },
      {
        path: 'recepty',
        loadComponent: () => import('./pages/recipes-home').then((m) => m.RecipesHome),
      },
    ],
  },
];
