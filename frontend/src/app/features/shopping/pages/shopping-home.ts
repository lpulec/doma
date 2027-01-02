import { Component, DestroyRef, effect, inject, signal, untracked } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { leaveWhenHouseholdIsLost } from '../../../core/auth/household-access';
import { PageActionSlot } from '../../../core/layout/page-action';
import { EmptyState } from '../../../shared/ui/empty-state';
import { ErrorState } from '../../../shared/ui/error-state';
import { Skeleton } from '../../../shared/ui/skeleton';
import { Overview } from '../data/overview';
import { ShoppingListApi } from '../data/shopping-list-api';
import { ListLink } from '../ui/list-link';

const CREATE = '/nakupni-seznamy/novy';

/** The overview of the lists. From 1024 px the chosen one is next to it, below on its own screen. */
@Component({
  selector: 'doma-shopping-home',
  imports: [EmptyState, ErrorState, ListLink, MatButton, RouterLink, RouterOutlet, Skeleton],
  template: `
    <div class="layout" [class.has-child]="hasChild()">
      <section class="overview" aria-labelledby="overviewHeading">
        <h1 class="pr-14 md:pr-0" id="overviewHeading">Nákupní seznamy</h1>
        <a matButton="filled" class="create mt-4 hidden! md:inline-flex!" [routerLink]="create">
          <span class="material-symbols-outlined mr-2" aria-hidden="true">add</span>
          Vytvořit seznam
        </a>

        @if (lists.hasValue()) {
          <ul class="lists">
            @for (list of lists.value().items; track list.id) {
              <li><doma-list-link [list]="list" /></li>
            }
          </ul>
          @if (lists.value().items.length === 0) {
            <doma-empty-state
              icon="shopping_cart"
              title="Zatím tu není žádný nákupní seznam"
              text="Seznamy uvidí celá vaše domácnost."
            />
          }
        } @else if (lists.error()) {
          <doma-error-state title="Seznamy se nepodařilo načíst" (retry)="lists.reload()" />
        } @else {
          <p class="sr-only" role="status">Načítám nákupní seznamy</p>
          <div class="mt-4 grid gap-3">
            @for (row of [1, 2, 3, 4]; track row) {
              <doma-skeleton class="h-18!" />
            }
          </div>
        }
      </section>
      <div class="pane">
        @if (!hasChild() && lists.hasValue() && lists.value().items.length > 0) {
          <p class="hint">Vyberte seznam</p>
        }
        <router-outlet (activate)="hasChild.set(true)" (deactivate)="hasChild.set(false)" />
      </div>
    </div>
  `,
  styles: `
    .lists {
      margin-top: 12px;
    }
    .lists li + li {
      border-top: 1px solid var(--mat-sys-outline-variant);
    }
    .create {
      width: 100%;
      max-width: 360px;
    }
    .hint {
      padding: 48px 0;
      text-align: center;
      color: var(--mat-sys-on-surface-variant);
    }
    @media (width < 1024px) {
      .has-child .overview,
      .layout:not(.has-child) .pane {
        display: none;
      }
    }
    @media (width >= 768px) {
      .pane {
        min-width: 0;
        padding: 20px;
        border-radius: var(--doma-shape-panel);
        background: var(--mat-sys-surface-container);
      }
    }
    @media (width >= 1024px) {
      .layout {
        display: grid;
        grid-template-columns: 320px minmax(0, 1fr);
        gap: 28px;
        min-height: calc(100dvh - 96px);
      }
    }
  `,
})
export class ShoppingHome {
  protected readonly lists = inject(ShoppingListApi).lists();
  protected readonly create = CREATE;
  protected readonly hasChild = signal(false);

  constructor() {
    const router = inject(Router);
    const slot = inject(PageActionSlot);
    // On a phone the button next to the navigation belongs to the overview only.
    effect(() => {
      if (this.hasChild()) {
        slot.clear();
      } else {
        slot.set({
          icon: 'add',
          label: 'Vytvořit seznam',
          run: () => void router.navigateByUrl(CREATE),
        });
      }
    });
    inject(DestroyRef).onDestroy(() => slot.clear());

    const overview = inject(Overview);
    const loaded = overview.changes();
    effect(() => {
      if (overview.changes() !== loaded) {
        untracked(() => this.lists.reload());
      }
    });
    leaveWhenHouseholdIsLost(() => this.lists.error());
  }
}
