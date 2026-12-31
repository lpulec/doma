import { Component, inject } from '@angular/core';
import { MatFabButton } from '@angular/material/button';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Logo } from '../../shared/ui/logo';
import { AccountMenu } from './account-menu';
import { NAV_ITEMS } from './nav-items';
import { PageActionSlot } from './page-action';

@Component({
  selector: 'doma-shell',
  imports: [AccountMenu, Logo, MatFabButton, RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <a class="skip" href="#obsah" (click)="skipTo($event, content)">Přeskočit na obsah</a>
    <div class="bar">
      <doma-logo class="brand wide" />
      <doma-logo class="brand narrow" [label]="false" />
      <nav aria-label="Hlavní navigace">
        @for (item of items; track item.path) {
          <a [routerLink]="item.path" routerLinkActive="active" ariaCurrentWhenActive="page">
            <span class="icon material-symbols-outlined" aria-hidden="true">{{ item.icon }}</span>
            <span>{{ item.label }}</span>
          </a>
        }
      </nav>
      @if (pageAction.action(); as action) {
        <button
          matFab
          class="action"
          type="button"
          [attr.aria-label]="action.label"
          (click)="action.run()"
        >
          <span class="material-symbols-outlined" aria-hidden="true">{{ action.icon }}</span>
        </button>
      }
      <doma-account-menu class="account wide" [detailed]="true" />
      <doma-account-menu class="account narrow" />
    </div>
    <main #content id="obsah" tabindex="-1">
      <doma-account-menu class="account-mobile" />
      <router-outlet />
    </main>
  `,
  styleUrl: './shell.scss',
})
export class Shell {
  protected readonly items = NAV_ITEMS;
  protected readonly pageAction = inject(PageActionSlot);

  // A plain fragment link would reload the page because of <base href>.
  protected skipTo(event: Event, content: HTMLElement): void {
    event.preventDefault();
    content.focus();
  }
}
