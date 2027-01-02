import { HttpErrorResponse } from '@angular/common/http';
import {
  Component,
  computed,
  DestroyRef,
  effect,
  inject,
  input,
  linkedSignal,
} from '@angular/core';
import { MatIconButton } from '@angular/material/button';
import { MatFormField } from '@angular/material/form-field';
import { MatPaginator, MatPaginatorIntl } from '@angular/material/paginator';
import { MatOption, MatSelect } from '@angular/material/select';
import { ActivatedRoute, Router } from '@angular/router';
import { Session } from '../../../core/auth/session';
import { startUrl } from '../../../core/auth/start-url';
import { PageActionSlot } from '../../../core/layout/page-action';
import { EmptyState } from '../../../shared/ui/empty-state';
import { ErrorState } from '../../../shared/ui/error-state';
import { Skeleton } from '../../../shared/ui/skeleton';
import { CreateShoppingList } from '../data/create-shopping-list';
import { shoppingListCreator } from '../data/open-shopping-list-dialog';
import { RecipeApi } from '../data/recipe-api';
import {
  fromQuery,
  PAGE_SIZES,
  RecipeListParams,
  RecipeSort,
  SORT_OPTIONS,
  sortOption,
  toQuery,
} from '../data/recipe-list-params';
import { RecipeSelection } from '../data/recipe-selection';
import { czechPaginator } from '../ui/czech-paginator';
import { RecipeCard } from '../ui/recipe-card';
import { SelectionBar } from '../ui/selection-bar';

@Component({
  selector: 'doma-recipes-home',
  imports: [
    EmptyState,
    ErrorState,
    MatFormField,
    MatIconButton,
    MatOption,
    MatPaginator,
    MatSelect,
    RecipeCard,
    SelectionBar,
    Skeleton,
  ],
  providers: [{ provide: MatPaginatorIntl, useFactory: czechPaginator }],
  template: `
    @if (isEmpty()) {
      <doma-empty-state
        class="mt-8 md:mt-16"
        icon="menu_book"
        title="Zatím tu není žádný recept"
        text="Recepty uvidí celá vaše domácnost."
      />
    } @else {
      <div class="my-4 flex items-center gap-2 md:justify-end">
        <mat-form-field class="flex-1 md:max-w-56" appearance="outline" subscriptSizing="dynamic">
          <mat-select
            aria-label="Řadit podle"
            [value]="params().sort"
            (valueChange)="sortBy($event)"
          >
            @for (option of sortOptions; track option.value) {
              <mat-option [value]="option.value">{{ option.label }}</mat-option>
            }
          </mat-select>
        </mat-form-field>
        <button
          matIconButton
          type="button"
          [attr.aria-label]="'Řazeno ' + directionLabel() + ', obrátit pořadí'"
          (click)="reverse()"
        >
          <span class="material-symbols-outlined" aria-hidden="true">{{
            params().direction === 'ASC' ? 'arrow_upward' : 'arrow_downward'
          }}</span>
        </button>
      </div>

      @if (items(); as items) {
        <ul class="cards">
          @for (recipe of items; track recipe.id) {
            <li>
              <doma-recipe-card
                [recipe]="recipe"
                [selected]="selection.has(recipe.id)"
                [disabled]="selection.isFull()"
                (toggled)="selection.toggle(recipe)"
              />
            </li>
          }
        </ul>
      } @else if (page.error()) {
        <doma-error-state title="Recepty se nepodařilo načíst" (retry)="page.reload()" />
      } @else {
        <p class="sr-only" role="status">Načítám recepty</p>
        <div class="cards">
          @for (card of placeholders(); track card) {
            <doma-skeleton class="placeholder" />
          }
        </div>
      }

      @if (total() > pageSizes[0]) {
        <mat-paginator
          class="mt-4"
          aria-label="Stránky s recepty"
          [length]="total()"
          [pageIndex]="params().page"
          [pageSize]="params().size"
          [pageSizeOptions]="pageSizes"
          (page)="turnTo($event.pageIndex, $event.pageSize)"
        />
      }
    }
    @if (selection.count() > 0) {
      <doma-selection-bar
        [count]="selection.count()"
        [limit]="selection.isFull() ? limit : undefined"
        (cleared)="selection.clear()"
        (create)="createList()"
      />
    }
  `,
  styles: `
    .cards {
      display: grid;
      grid-template-columns: minmax(0, 1fr);
      gap: 12px 16px;

      @media (width >= 900px) {
        grid-template-columns: repeat(2, minmax(0, 1fr));
      }
    }
    .placeholder {
      height: 102px;
      border-radius: var(--doma-shape-card);
    }
    mat-paginator {
      background: transparent;
    }
  `,
})
export class RecipesHome {
  private readonly api = inject(RecipeApi);
  private readonly session = inject(Session);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  // Query parameters of the address.
  readonly strana = input<string>();
  readonly velikost = input<string>();
  readonly razeni = input<string>();
  readonly smer = input<string>();

  private readonly lists = inject(CreateShoppingList);
  private readonly openListDialog = shoppingListCreator();

  protected readonly selection = inject(RecipeSelection);
  protected readonly limit = `Najednou jde vybrat nejvýše ${this.selection.max} receptů`;
  protected readonly sortOptions = SORT_OPTIONS;
  protected readonly pageSizes = PAGE_SIZES;
  protected readonly params = computed(() =>
    fromQuery({
      strana: this.strana(),
      velikost: this.velikost(),
      razeni: this.razeni(),
      smer: this.smer(),
    }),
  );
  protected readonly page = this.api.list(this.params);
  /** The last known count, so that the paginator stays in place while another page is loading. */
  protected readonly total = linkedSignal<number | undefined, number>({
    source: () => (this.page.hasValue() ? this.page.value().totalItems : undefined),
    computation: (total, previous) => total ?? previous?.value ?? 0,
  });
  protected readonly isEmpty = computed(
    () => this.page.hasValue() && this.page.value().totalItems === 0,
  );
  /** Nothing for a page after the last one, which is being replaced. */
  protected readonly items = computed(() => {
    const items = this.page.hasValue() ? this.page.value().items : [];
    return items.length > 0 ? items : undefined;
  });
  protected readonly placeholders = computed(() =>
    Array.from({ length: this.params().size }, (_, index) => index),
  );
  protected readonly directionLabel = computed(() => {
    const { sort, direction } = this.params();
    return sortOption(sort).directionLabels[direction];
  });

  constructor() {
    const slot = inject(PageActionSlot);
    slot.set({ icon: 'add', label: 'Přidat recept', run: () => void this.add() });
    inject(DestroyRef).onDestroy(() => slot.clear());

    // The page may no longer exist, e.g. after its last recipe has been deleted.
    effect(() => {
      if (this.page.hasValue()) {
        const { items, totalItems, page, size } = this.page.value();
        const lastPage = Math.max(0, Math.ceil(totalItems / size) - 1);
        if (items.length === 0 && page > lastPage) {
          void this.show({ page: lastPage }, true);
        }
      }
    });

    // Someone else may have removed the user from the household in the meantime.
    effect(() => {
      const error = this.page.error();
      if (error instanceof HttpErrorResponse && error.status === 404) {
        void this.leaveHousehold();
      }
    });
  }

  protected sortBy(sort: RecipeSort): void {
    void this.show({ sort, direction: sortOption(sort).direction, page: 0 });
  }

  protected reverse(): void {
    void this.show({ direction: this.params().direction === 'ASC' ? 'DESC' : 'ASC', page: 0 });
  }

  protected turnTo(page: number, size: number): void {
    void this.show({ page: size === this.params().size ? page : 0, size });
  }

  protected createList(): Promise<void> {
    return this.openListDialog({
      selection: this.selection,
      field: 'recipeIds',
      create: (name, recipeIds) => this.lists.fromRecipes({ name, recipeIds }),
      removedText: (name) => `Recept ${name} mezitím někdo smazal, odebrali jsme ho z výběru.`,
      reload: () => this.page.reload(),
    });
  }

  private add(): Promise<boolean> {
    return this.router.navigate(['novy'], {
      relativeTo: this.route,
      queryParamsHandling: 'preserve',
    });
  }

  private show(change: Partial<RecipeListParams>, replaceUrl = false): Promise<boolean> {
    return this.router.navigate([], {
      relativeTo: this.route,
      queryParams: toQuery({ ...this.params(), ...change }),
      replaceUrl,
    });
  }

  private async leaveHousehold(): Promise<void> {
    try {
      const user = await this.session.reload();
      if (!user?.memberships.length) {
        await this.router.navigateByUrl(startUrl(user));
      }
    } catch {
      // The screen already shows the failed load with a retry.
    }
  }
}
