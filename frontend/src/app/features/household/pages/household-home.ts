import { BreakpointObserver } from '@angular/cdk/layout';
import { HttpErrorResponse } from '@angular/common/http';
import {
  Component,
  computed,
  DestroyRef,
  effect,
  inject,
  inputBinding,
  outputBinding,
} from '@angular/core';
import { MatBottomSheet } from '@angular/material/bottom-sheet';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { Session } from '../../../core/auth/session';
import { startUrl } from '../../../core/auth/start-url';
import { isCommonError, problemText } from '../../../core/http/problem';
import { PageActionSlot } from '../../../core/layout/page-action';
import { ConfirmData, ConfirmDialog } from '../../../shared/ui/confirm-dialog';
import { EmptyState } from '../../../shared/ui/empty-state';
import { ErrorState } from '../../../shared/ui/error-state';
import { Skeleton } from '../../../shared/ui/skeleton';
import { HouseholdApi, Member, MemberRequest } from '../data/household-api';
import { memberCount } from '../data/member-count';
import { MemberList } from '../ui/member-list';

const PHONE = '(width < 768px)';

@Component({
  selector: 'doma-household-home',
  imports: [EmptyState, ErrorState, MatButton, MemberList, Skeleton],
  template: `
    <header class="flex items-start justify-between gap-4 pr-14 md:pr-0">
      <div>
        <h1>{{ name() }}</h1>
        @if (household.hasValue()) {
          <p class="count">{{ count() }}</p>
        }
      </div>
      @if (session.isAdmin()) {
        <button matButton="filled" class="hidden! md:inline-flex!" type="button" (click)="add()">
          <span class="material-symbols-outlined mr-2" aria-hidden="true">person_add</span>
          Přidat člena
        </button>
      }
    </header>

    <div class="mt-4 md:mt-7">
      @if (household.hasValue()) {
        <doma-member-list
          [members]="household.value().members"
          [ownId]="session.membership()?.member?.id"
          [editable]="session.isAdmin()"
          (edit)="edit($event)"
          (remove)="remove($event)"
        />
        @if (household.value().members.length === 0) {
          <doma-empty-state
            icon="groups"
            title="Domácnost nemá žádné členy"
            text="Členy přidává správce domácnosti."
          />
        }
      } @else if (household.error()) {
        <doma-error-state title="Členy se nepodařilo načíst" (retry)="household.reload()" />
      } @else {
        <p class="sr-only" role="status">Načítám členy</p>
        @for (row of [1, 2, 3]; track row) {
          <div class="flex items-center gap-3 py-3.5">
            <doma-skeleton class="avatar" />
            <div class="grid flex-1 gap-2">
              <doma-skeleton class="w-40" />
              <doma-skeleton class="w-24" />
            </div>
          </div>
        }
      }
    </div>
  `,
  styles: `
    .count {
      color: var(--mat-sys-on-surface-variant);
    }
    .avatar {
      width: 48px;
      height: 48px;
      border-radius: var(--doma-shape-arch);
    }
  `,
})
export class HouseholdHome {
  protected readonly session = inject(Session);
  private readonly api = inject(HouseholdApi);
  private readonly router = inject(Router);
  private readonly dialog = inject(MatDialog);
  private readonly bottomSheet = inject(MatBottomSheet);
  private readonly snackBar = inject(MatSnackBar);
  private readonly breakpoints = inject(BreakpointObserver);

  protected readonly household = this.api.household(this.session.householdId);
  protected readonly name = computed(() => this.session.membership()?.householdName);
  protected readonly count = computed(() =>
    this.household.hasValue() ? memberCount(this.household.value().members.length) : '',
  );

  constructor() {
    const slot = inject(PageActionSlot);
    effect(() => {
      if (this.session.isAdmin()) {
        slot.set({ icon: 'person_add', label: 'Přidat člena', run: () => void this.add() });
      } else {
        slot.clear();
      }
    });
    inject(DestroyRef).onDestroy(() => slot.clear());

    // Someone else may have removed the user in the meantime.
    effect(() => {
      const error = this.household.error();
      if (error instanceof HttpErrorResponse && error.status === 404) {
        void this.syncUser();
      }
    });
  }

  protected add(): Promise<void> {
    return this.openForm(undefined, async (householdId, request) => {
      await firstValueFrom(this.api.addMember(householdId, request));
      return `${request.name}: přidáno`;
    });
  }

  protected edit(member: Member): Promise<void> {
    return this.openForm(member, async (householdId, request) => {
      await firstValueFrom(this.api.updateMember(householdId, member.id, request));
      return `${request.name}: uloženo`;
    });
  }

  protected async remove(member: Member): Promise<void> {
    const householdId = this.session.householdId();
    const data: ConfirmData = {
      title: `Odebrat člena ${member.name}?`,
      text: 'Ztratí přístup k domácnosti. Kdykoli ho můžete přidat znovu.',
      action: 'Odebrat',
    };
    const dialog = this.dialog.open<ConfirmDialog, ConfirmData, boolean>(ConfirmDialog, { data });
    if (!(await firstValueFrom(dialog.afterClosed())) || !householdId) {
      return;
    }
    try {
      await firstValueFrom(this.api.removeMember(householdId, member.id));
      await this.finish(`${member.name}: odebráno`);
    } catch (error) {
      if (!isCommonError(error)) {
        this.announce(problemText(error));
      }
    }
  }

  private async openForm(
    member: Member | undefined,
    send: (householdId: string, request: MemberRequest) => Promise<string>,
  ): Promise<void> {
    const householdId = this.session.householdId();
    if (!householdId) {
      return;
    }
    const { MemberForm } = await import('../ui/member-form');
    const save = async (request: MemberRequest) => this.finish(await send(householdId, request));
    const config = {
      ariaLabel: member ? 'Upravit člena' : 'Přidat člena',
      bindings: [
        inputBinding('member', () => member),
        inputBinding('save', () => save),
        outputBinding('closed', () => close()),
      ],
    };
    let close: () => void;
    if (this.breakpoints.isMatched(PHONE)) {
      const sheet = this.bottomSheet.open(MemberForm, config);
      close = () => sheet.dismiss();
    } else {
      const dialog = this.dialog.open(MemberForm, { ...config, width: '440px' });
      close = () => dialog.close();
    }
  }

  private async finish(message: string): Promise<void> {
    this.announce(message);
    this.household.reload();
    await this.syncUser();
  }

  /** The user may have changed their own role or left the household. */
  private async syncUser(): Promise<void> {
    try {
      const user = await this.session.reload();
      if (!user?.memberships.length) {
        await this.router.navigateByUrl(startUrl(user));
      }
    } catch (error) {
      this.announce(problemText(error));
    }
  }

  private announce(message: string): void {
    this.snackBar.open(message, undefined, { duration: 5000 });
  }
}
