import { Component, computed, input, output } from '@angular/core';
import { MatIconButton } from '@angular/material/button';
import { MatCheckbox } from '@angular/material/checkbox';
import { MatPaginator, MatPaginatorIntl, PageEvent } from '@angular/material/paginator';
import { ErrorState } from '../../../shared/ui/error-state';
import { Skeleton } from '../../../shared/ui/skeleton';
import { MealPlanRecipe } from '../data/meal-plan-api';
import { RecipePage } from '../data/recipe-api';
import { PAGE_SIZES } from '../data/recipe-list-params';
import { MAX_RECIPES } from '../data/recipe-selection';
import { czechPaginator } from './czech-paginator';

/** The chosen recipes on top, all recipes to choose from below them. */
@Component({
  selector: 'doma-recipe-picker',
  imports: [ErrorState, MatCheckbox, MatIconButton, MatPaginator, Skeleton],
  providers: [{ provide: MatPaginatorIntl, useFactory: czechPaginator }],
  template: `
    @if (chosen().length > 0) {
      <h3>Vybrané recepty ({{ chosen().length }})</h3>
      <ol aria-label="Vybrané recepty">
        @for (recipe of chosen(); track recipe.id) {
          <li>
            <span>{{ recipe.name }}</span>
            <button
              matIconButton
              type="button"
              [attr.aria-label]="'Odebrat recept ' + recipe.name"
              (click)="removed.emit(recipe.id)"
            >
              <span class="material-symbols-outlined" aria-hidden="true">delete</span>
            </button>
          </li>
        }
      </ol>
    }

    <h3>Všechny recepty</h3>
    @if (page(); as page) {
      <ul aria-label="Všechny recepty">
        @for (recipe of page.items; track recipe.id) {
          <li>
            <mat-checkbox
              [checked]="chosenIds().has(recipe.id)"
              [disabled]="isFull() && !chosenIds().has(recipe.id)"
              (change)="toggled.emit({ id: recipe.id, name: recipe.name })"
            >
              {{ recipe.name }}
            </mat-checkbox>
          </li>
        }
      </ul>
      @if (page.totalItems === 0) {
        <p class="muted">Zatím tu není žádný recept</p>
      }
      @if (page.totalItems > pageSizes[0]) {
        <mat-paginator
          aria-label="Stránky s recepty"
          [length]="page.totalItems"
          [pageIndex]="page.page"
          [pageSize]="page.size"
          [pageSizeOptions]="pageSizes"
          (page)="turned.emit($event)"
        />
      }
    } @else if (failed()) {
      <doma-error-state title="Recepty se nepodařilo načíst" (retry)="retried.emit()" />
    } @else {
      <p class="sr-only" role="status">Načítám recepty</p>
      <div class="grid gap-3">
        @for (row of [1, 2, 3, 4]; track row) {
          <doma-skeleton class="h-10!" />
        }
      </div>
    }
    @if (isFull()) {
      <p class="muted" role="status">Plán může mít nejvýše {{ max }} receptů.</p>
    }
  `,
  styles: `
    :host {
      display: grid;
      gap: 8px;
      width: 100%;
    }
    h3 {
      margin-top: 8px;
      font-weight: 700;
    }
    li {
      display: flex;
      align-items: center;
      justify-content: space-between;
      min-height: 48px;
      overflow-wrap: anywhere;
    }
    li + li {
      border-top: 1px solid var(--mat-sys-outline-variant);
    }
    .muted {
      color: var(--mat-sys-on-surface-variant);
    }
    mat-paginator {
      background: transparent;
    }
  `,
})
export class RecipePicker {
  readonly chosen = input.required<readonly MealPlanRecipe[]>();
  /** The shown page of all recipes, nothing while it is loading. */
  readonly page = input<RecipePage>();
  readonly failed = input(false);
  readonly toggled = output<MealPlanRecipe>();
  readonly removed = output<string>();
  readonly turned = output<PageEvent>();
  readonly retried = output();

  protected readonly max = MAX_RECIPES;
  protected readonly pageSizes = PAGE_SIZES;
  protected readonly chosenIds = computed(() => new Set(this.chosen().map(({ id }) => id)));
  protected readonly isFull = computed(() => this.chosen().length >= MAX_RECIPES);
}
