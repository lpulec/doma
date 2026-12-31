import { Component, computed, inject, input } from '@angular/core';
import { MatMenu, MatMenuItem, MatMenuTrigger } from '@angular/material/menu';
import { Router } from '@angular/router';
import { Avatar } from '../../shared/ui/avatar';
import { isCommonError } from '../http/problem';
import { Session } from '../auth/session';

@Component({
  selector: 'doma-account-menu',
  imports: [Avatar, MatMenu, MatMenuItem, MatMenuTrigger],
  template: `
    <button type="button" [matMenuTriggerFor]="menu" [attr.aria-label]="'Účet: ' + name()">
      <doma-avatar [name]="name()" [small]="true" />
      @if (detailed()) {
        <span class="detail" aria-hidden="true">
          <span class="name">{{ name() }}</span>
          <span class="household">{{ household() }}</span>
        </span>
      }
    </button>
    <mat-menu #menu="matMenu">
      <p class="email">{{ session.user()?.email }}</p>
      <button mat-menu-item type="button" (click)="logout()">
        <span class="material-symbols-outlined icon" aria-hidden="true">logout</span>
        Odhlásit se
      </button>
    </mat-menu>
  `,
  styles: `
    button:not(.mat-mdc-menu-item) {
      display: flex;
      align-items: center;
      gap: 12px;
      min-width: 44px;
      min-height: 44px;
      justify-content: center;
      border-radius: var(--doma-shape-control);
      text-align: start;
      cursor: pointer;
    }
    .detail {
      display: grid;
      line-height: 1.3;
    }
    .name {
      font-weight: 600;
    }
    .household {
      font-size: 0.8125rem;
      color: var(--mat-sys-on-surface-variant);
    }
    .email {
      padding: 8px 16px;
      font-size: 0.875rem;
      color: var(--mat-sys-on-surface-variant);
    }
    .icon {
      margin-inline-end: 12px;
      vertical-align: middle;
    }
  `,
})
export class AccountMenu {
  protected readonly session = inject(Session);
  private readonly router = inject(Router);

  /** Shows the name and the household next to the avatar. */
  readonly detailed = input(false);

  protected readonly name = computed(
    () => this.session.membership()?.member.name ?? this.session.user()?.email ?? '',
  );
  protected readonly household = computed(() => this.session.membership()?.householdName);

  protected async logout(): Promise<void> {
    try {
      await this.session.logout();
      await this.router.navigateByUrl('/prihlaseni');
    } catch (error) {
      if (!isCommonError(error)) {
        throw error;
      }
    }
  }
}
