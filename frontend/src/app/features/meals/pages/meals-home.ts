import { Component, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatTabLink, MatTabNav, MatTabNavPanel } from '@angular/material/tabs';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { PageActionSlot } from '../../../core/layout/page-action';

@Component({
  selector: 'doma-meals-home',
  imports: [
    MatButton,
    MatTabLink,
    MatTabNav,
    MatTabNavPanel,
    RouterLink,
    RouterLinkActive,
    RouterOutlet,
  ],
  template: `
    <header class="flex min-h-12 items-center justify-between gap-4 pr-14 md:pr-0">
      <h1>Stravování</h1>
      @if (pageAction.action(); as action) {
        <button
          matButton="filled"
          class="hidden! md:inline-flex!"
          type="button"
          (click)="action.run()"
        >
          <span class="material-symbols-outlined mr-2" aria-hidden="true">{{ action.icon }}</span>
          {{ action.label }}
        </button>
      }
    </header>
    <nav
      mat-tab-nav-bar
      class="mt-3"
      aria-label="Stravování"
      mat-stretch-tabs="false"
      [tabPanel]="panel"
    >
      @for (section of sections; track section.path) {
        <a
          mat-tab-link
          [routerLink]="section.path"
          routerLinkActive
          #link="routerLinkActive"
          [active]="link.isActive"
        >
          <span class="material-symbols-outlined icon-filled mr-2" aria-hidden="true">{{
            section.icon
          }}</span>
          {{ section.label }}
        </a>
      }
    </nav>
    <mat-tab-nav-panel #panel>
      <router-outlet />
    </mat-tab-nav-panel>
  `,
})
export class MealsHome {
  /** Set by the page in the current tab. */
  protected readonly pageAction = inject(PageActionSlot);
  protected readonly sections = [
    { path: 'recepty', label: 'Recepty', icon: 'menu_book' },
    { path: 'plany', label: 'Stravovací plány', icon: 'event_note' },
  ] as const;
}
