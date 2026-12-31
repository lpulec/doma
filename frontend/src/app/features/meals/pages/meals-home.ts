import { Component } from '@angular/core';
import { MatTabLink, MatTabNav, MatTabNavPanel } from '@angular/material/tabs';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'doma-meals-home',
  imports: [MatTabLink, MatTabNav, MatTabNavPanel, RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <h1>Stravování</h1>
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
  protected readonly sections = [{ path: 'recepty', label: 'Recepty', icon: 'menu_book' }] as const;
}
