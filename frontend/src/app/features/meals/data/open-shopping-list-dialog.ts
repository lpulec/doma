import { inject } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { toProblem } from '../../../core/http/problem';
import type { ShoppingListDialogData } from '../ui/shopping-list-dialog';
import { offeredName } from './create-shopping-list';
import { Selection } from './recipe-selection';

interface Source {
  readonly selection: Selection;
  /** The field of the request with the chosen IDs. */
  readonly field: 'recipeIds' | 'mealPlanIds';
  readonly create: (name: string, ids: string[]) => Promise<unknown>;
  /** Names what has been removed from the selection because it cannot be used. */
  readonly removedText: (name: string) => string;
  /** Called after that, to load the current ones. */
  readonly reload: () => void;
}

/** Offers a name, creates the list and goes to the overview. Call from an injection context. */
export function shoppingListCreator(): (source: Source) => Promise<void> {
  const dialog = inject(MatDialog);
  const snackBar = inject(MatSnackBar);
  const router = inject(Router);

  return async ({ selection, field, create, removedText, reload }) => {
    const { ShoppingListDialog } = await import('../ui/shopping-list-dialog');
    let createdName = '';
    const data: ShoppingListDialogData = {
      offeredName: offeredName(selection.names()),
      canCreate: () => selection.count() > 0,
      create: async (name) => {
        const ids = selection.ids();
        try {
          await create(name, ids);
          createdName = name;
          return undefined;
        } catch (error) {
          const wrong = toProblem(error)?.errors?.[0]?.field;
          if (wrong === field) {
            return 'Seznam by byl příliš velký. Vyberte méně receptů.';
          }
          const index = new RegExp(`^${field}\\[(\\d+)\\]$`).exec(wrong ?? '')?.[1];
          const id = index === undefined ? undefined : ids[Number(index)];
          const removed = id === undefined ? undefined : selection.nameOf(id);
          if (id === undefined || removed === undefined) {
            throw error;
          }
          selection.remove(id);
          reload();
          return removedText(removed);
        }
      },
    };
    const ref = dialog.open(ShoppingListDialog, { data, width: '440px' });
    if (await firstValueFrom(ref.afterClosed())) {
      selection.clear();
      snackBar.open(`${createdName}: vytvořeno`, undefined, { duration: 5000 });
      await router.navigateByUrl('/nakupni-seznamy');
    }
  };
}
