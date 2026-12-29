import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { NAV_ITEMS } from './nav-items';

@Component({
  selector: 'doma-shell',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <nav
      aria-label="Hlavní navigace"
      class="fixed inset-x-0 bottom-0 z-10 flex justify-around gap-2 px-2 pt-3 pb-4
             bg-[var(--mat-sys-surface-container)] md:inset-y-0 md:right-auto md:w-20
             md:flex-col md:items-center md:justify-start md:gap-3 md:px-0 md:pt-12"
    >
      @for (item of items; track item.path) {
        <a
          [routerLink]="item.path"
          routerLinkActive="active"
          ariaCurrentWhenActive="page"
          class="nav-link group flex min-h-11 min-w-11 flex-col items-center gap-1 text-xs
                 text-[var(--mat-sys-on-surface-variant)] no-underline"
        >
          <span
            class="flex h-8 w-16 items-center justify-center rounded-full
                   group-[.active]:bg-[var(--mat-sys-secondary-container)]
                   group-[.active]:text-[var(--mat-sys-on-secondary-container)]"
            aria-hidden="true"
          >
            <span class="material-symbols-outlined">{{ item.icon }}</span>
          </span>
          <span
            class="group-[.active]:font-semibold group-[.active]:text-[var(--mat-sys-on-surface)]"
            >{{ item.label }}</span
          >
        </a>
      }
    </nav>
    <main class="min-h-screen px-4 pt-6 pb-28 md:pb-6 md:pl-24">
      <router-outlet />
    </main>
  `,
})
export class Shell {
  protected readonly items = NAV_ITEMS;
}
