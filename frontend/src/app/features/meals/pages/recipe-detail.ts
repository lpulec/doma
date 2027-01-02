import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, input, linkedSignal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { isCommonError, problemText } from '../../../core/http/problem';
import { formatAmount } from '../../../shared/ingredients/amount';
import { ConfirmData, ConfirmDialog } from '../../../shared/ui/confirm-dialog';
import { EmptyState } from '../../../shared/ui/empty-state';
import { ErrorState } from '../../../shared/ui/error-state';
import { Skeleton } from '../../../shared/ui/skeleton';
import { portionCount } from '../data/plural';
import { RecipeApi } from '../data/recipe-api';
import { DifficultyMark } from '../ui/difficulty-mark';
import { RatingSummary } from '../ui/rating-summary';
import { StarRating } from '../ui/star-rating';

const LIST = '/stravovani/recepty';
const DATE = new Intl.DateTimeFormat('cs', { dateStyle: 'long' });

@Component({
  selector: 'doma-recipe-detail',
  imports: [
    DifficultyMark,
    EmptyState,
    ErrorState,
    MatButton,
    RatingSummary,
    RouterLink,
    Skeleton,
    StarRating,
  ],
  template: `
    <a matButton class="back" [routerLink]="list" queryParamsHandling="preserve">
      <span class="material-symbols-outlined mr-2" aria-hidden="true">arrow_back</span>
      Zpět na recepty
    </a>

    @if (recipe.hasValue()) {
      @let value = recipe.value();
      <article class="mt-2">
        <header class="flex flex-col gap-4 md:flex-row md:items-start md:justify-between">
          <div class="min-w-0">
            <h1>{{ value.name }}</h1>
            <p class="meta">
              <doma-difficulty-mark [difficulty]="value.difficulty" />
              <span class="portions">
                <span class="material-symbols-outlined" aria-hidden="true">restaurant</span>
                {{ portions() }}
              </span>
            </p>
            @if (value.labels.length > 0) {
              <ul class="labels" aria-label="Štítky">
                @for (label of value.labels; track label) {
                  <li>{{ label }}</li>
                }
              </ul>
            }
          </div>
          @if (value.editable) {
            <div class="flex flex-none gap-2">
              <a matButton="outlined" routerLink="upravit" queryParamsHandling="preserve"
                >Upravit</a
              >
              <button matButton type="button" (click)="remove()">Smazat</button>
            </div>
          }
        </header>

        <section class="rating" aria-label="Hodnocení">
          <doma-rating-summary [rating]="value.rating" />
          <div>
            <doma-star-rating [value]="ownStars()" (rate)="rate($event)" />
            @if (value.rating.count === 0) {
              <p class="muted" aria-hidden="true">Zatím nehodnoceno</p>
            }
          </div>
        </section>

        <div class="content">
          <section>
            <h2>Ingredience</h2>
            <ul class="ingredients">
              @for (ingredient of ingredients(); track $index) {
                <li>
                  <span>{{ ingredient.name }}</span>
                  <span class="amount">{{ ingredient.amount }}</span>
                </li>
              }
            </ul>
          </section>
          <div class="grid content-start gap-7">
            @if (value.instructions) {
              <section>
                <h2>Postup přípravy</h2>
                <p class="text">{{ value.instructions }}</p>
              </section>
            }
            @if (value.notes) {
              <section>
                <h2>Poznámky</h2>
                <p class="text">{{ value.notes }}</p>
              </section>
            }
          </div>
        </div>
        <p class="muted mt-8">Přidal(a) {{ value.authorName }}, {{ createdAt() }}</p>
      </article>
    } @else if (isMissing()) {
      <doma-empty-state
        class="mt-8"
        icon="menu_book"
        title="Recept už neexistuje"
        text="Nejspíš ho někdo z domácnosti smazal."
      />
      <p class="text-center">
        <a matButton="filled" [routerLink]="list" queryParamsHandling="preserve">Zpět na recepty</a>
      </p>
    } @else if (recipe.error()) {
      <doma-error-state title="Recept se nepodařilo načíst" (retry)="recipe.reload()" />
    } @else {
      <p class="sr-only" role="status">Načítám recept</p>
      <div class="mt-4 grid gap-4">
        <doma-skeleton class="h-9! max-w-96" />
        <doma-skeleton class="max-w-60" />
        <doma-skeleton class="mt-4 h-40!" />
      </div>
    }
  `,
  styles: `
    .back {
      margin-left: -12px;
    }
    h1,
    .text,
    li {
      overflow-wrap: anywhere;
    }
    h2 {
      margin-bottom: 8px;
      font-size: 1.25rem;
      font-weight: 700;
      letter-spacing: -0.01em;
    }
    .meta {
      display: flex;
      gap: 18px;
      margin-top: 8px;
      color: var(--mat-sys-on-surface-variant);
    }
    .portions {
      display: inline-flex;
      align-items: center;
      gap: 7px;
    }
    .portions .material-symbols-outlined {
      font-size: 1.25rem;
    }
    .labels {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;
      margin-top: 12px;
      font-size: 0.875rem;
      font-weight: 500;
    }
    .labels li {
      padding: 3px 11px;
      border-radius: 9px;
      background: var(--mat-sys-secondary-container);
      color: var(--mat-sys-on-secondary-container);
    }
    .rating {
      display: flex;
      align-items: center;
      gap: 18px;
      margin: 24px 0 28px;
    }
    .content {
      display: grid;
      gap: 28px 48px;

      @media (width >= 1024px) {
        grid-template-columns: minmax(0, 2fr) minmax(0, 3fr);
      }
    }
    .ingredients li {
      display: flex;
      justify-content: space-between;
      gap: 16px;
      padding: 10px 0;
    }
    .ingredients li + li {
      border-top: 1px solid var(--mat-sys-outline-variant);
    }
    .amount {
      flex: none;
      font-weight: 600;
    }
    .text {
      max-width: 68ch;
      white-space: pre-line;
    }
    .muted {
      font-size: 0.875rem;
      color: var(--mat-sys-on-surface-variant);
    }
  `,
})
export class RecipeDetail {
  private readonly api = inject(RecipeApi);
  private readonly router = inject(Router);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  /** From the address. */
  readonly recipeId = input.required<string>();

  protected readonly list = LIST;
  protected readonly recipe = this.api.recipe(this.recipeId);
  protected readonly isMissing = computed(() => {
    const error = this.recipe.error();
    return error instanceof HttpErrorResponse && error.status === 404;
  });
  protected readonly portions = computed(() =>
    this.recipe.hasValue() ? portionCount(this.recipe.value().portions) : '',
  );
  protected readonly createdAt = computed(() =>
    this.recipe.hasValue() ? DATE.format(new Date(this.recipe.value().createdAt)) : '',
  );
  protected readonly ingredients = computed(() =>
    this.recipe.hasValue()
      ? this.recipe.value().ingredients.map(({ name, amount, unit }) => ({
          name,
          amount: amount === undefined ? '' : [formatAmount(amount), unit].join(' ').trim(),
        }))
      : [],
  );
  private readonly savedStars = computed(() =>
    this.recipe.hasValue() ? this.recipe.value().rating.own : undefined,
  );
  /** The choice of the user, shown before the server confirms it. */
  protected readonly ownStars = linkedSignal(() => this.savedStars());
  private isRating = false;

  /** Saves one rating at a time. A choice made in the meantime is sent afterwards. */
  protected async rate(stars: number): Promise<void> {
    this.ownStars.set(stars);
    if (this.isRating) {
      return;
    }
    this.isRating = true;
    const id = this.recipeId();
    try {
      let next: number | undefined = stars;
      while (next !== undefined) {
        const sent: number = next;
        const rating = await firstValueFrom(this.api.rate(id, sent));
        const wanted = this.ownStars();
        this.recipe.update((recipe) => recipe && { ...recipe, rating });
        next = wanted === sent ? undefined : wanted;
        this.ownStars.set(wanted);
      }
    } catch (error) {
      this.ownStars.set(this.savedStars());
      this.announceUncommon(error);
    } finally {
      this.isRating = false;
    }
  }

  protected async remove(): Promise<void> {
    if (!this.recipe.hasValue()) {
      return;
    }
    const { id, name } = this.recipe.value();
    const data: ConfirmData = {
      title: `Smazat recept ${name}?`,
      text: 'Smaže se natrvalo i se všemi hodnoceními a zmizí i ze stravovacích plánů. Nejde to vrátit zpět.',
      action: 'Smazat',
    };
    const dialog = this.dialog.open<ConfirmDialog, ConfirmData, boolean>(ConfirmDialog, { data });
    if (!(await firstValueFrom(dialog.afterClosed()))) {
      return;
    }
    try {
      await firstValueFrom(this.api.remove(id));
      this.announce(`${name}: smazáno`);
      await this.router.navigate([LIST], { queryParamsHandling: 'preserve', replaceUrl: true });
    } catch (error) {
      this.announceUncommon(error);
      this.recipe.reload();
    }
  }

  private announceUncommon(error: unknown): void {
    if (!isCommonError(error)) {
      this.announce(problemText(error));
    }
  }

  private announce(message: string): void {
    this.snackBar.open(message, undefined, { duration: 5000 });
  }
}
