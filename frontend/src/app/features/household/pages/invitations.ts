import { Component, computed, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom, Observable } from 'rxjs';
import { Session } from '../../../core/auth/session';
import { CurrentUser } from '../../../core/auth/session-api';
import { startUrl } from '../../../core/auth/start-url';
import { isCommonError, problemText } from '../../../core/http/problem';
import { ConfirmData, ConfirmDialog } from '../../../shared/ui/confirm-dialog';
import { HouseholdApi } from '../data/household-api';

type Invitation = CurrentUser['invitations'][number];

@Component({
  selector: 'doma-invitations',
  imports: [MatButton, RouterLink],
  template: `
    @if (single(); as invitation) {
      <h1>Domácnost {{ invitation.householdName }} vás přidala</h1>
    } @else {
      <h1>Vyberte si domácnost</h1>
    }
    <p class="muted mt-2 mb-6">Po připojení uvidíte její členy a společné recepty.</p>

    <ul class="grid gap-8">
      @for (invitation of invitations(); track invitation.id) {
        <li class="grid gap-3">
          @if (!single()) {
            <h2 class="text-xl font-bold">{{ invitation.householdName }}</h2>
          }
          <button matButton="filled" type="button" [disabled]="busy()" (click)="accept(invitation)">
            Připojit se
          </button>
          <button
            matButton="outlined"
            type="button"
            [disabled]="busy()"
            (click)="decline(invitation)"
          >
            Odmítnout
          </button>
        </li>
      }
    </ul>
    <p class="muted mt-6 text-center">nebo</p>
    <a matButton class="mt-2 w-full" routerLink="/zalozeni-domacnosti">Založit vlastní domácnost</a>
  `,
  styles: `
    .muted {
      color: var(--mat-sys-on-surface-variant);
    }
  `,
})
export class Invitations {
  private readonly api = inject(HouseholdApi);
  private readonly session = inject(Session);
  private readonly router = inject(Router);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  protected readonly invitations = computed(() => this.session.user()?.invitations ?? []);
  protected readonly single = computed(() =>
    this.invitations().length === 1 ? this.invitations()[0] : undefined,
  );
  protected readonly busy = signal(false);

  protected accept(invitation: Invitation): Promise<void> {
    return this.answer(this.api.acceptInvitation(invitation.id));
  }

  protected async decline(invitation: Invitation): Promise<void> {
    const data: ConfirmData = {
      title: 'Odmítnout pozvánku?',
      text: `Do domácnosti ${invitation.householdName} vás pak musí správce přidat znovu.`,
      action: 'Odmítnout',
    };
    const dialog = this.dialog.open<ConfirmDialog, ConfirmData, boolean>(ConfirmDialog, { data });
    if (await firstValueFrom(dialog.afterClosed())) {
      await this.answer(this.api.declineInvitation(invitation.id));
    }
  }

  private async answer(request: Observable<unknown>): Promise<void> {
    this.busy.set(true);
    try {
      await firstValueFrom(request);
    } catch (error) {
      if (!isCommonError(error)) {
        this.snackBar.open(problemText(error), 'Zavřít', { duration: 6000 });
      }
    }
    try {
      // Reload after a failure too, the invitation may be gone.
      await this.router.navigateByUrl(startUrl(await this.session.reload()));
    } catch (error) {
      this.snackBar.open(problemText(error), 'Zavřít', { duration: 6000 });
    } finally {
      this.busy.set(false);
    }
  }
}
