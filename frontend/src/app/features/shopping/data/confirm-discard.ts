import { MatDialog } from '@angular/material/dialog';
import { firstValueFrom } from 'rxjs';
import { ConfirmData, ConfirmDialog } from '../../../shared/ui/confirm-dialog';

/** Asks before unsaved changes are lost. */
export async function confirmDiscard(dialog: MatDialog): Promise<boolean> {
  const data: ConfirmData = {
    title: 'Zahodit změny?',
    text: 'Neuložené změny seznamu se ztratí.',
    action: 'Zahodit',
  };
  const ref = dialog.open<ConfirmDialog, ConfirmData, boolean>(ConfirmDialog, { data });
  return (await firstValueFrom(ref.afterClosed())) ?? false;
}
