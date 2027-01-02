import { Location } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { PageEvent } from '@angular/material/paginator';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { EmptyState } from '../../../shared/ui/empty-state';
import { ErrorState } from '../../../shared/ui/error-state';
import { Skeleton } from '../../../shared/ui/skeleton';
import { MealPlanApi, MealPlanRequest } from '../data/meal-plan-api';
import { RecipeApi } from '../data/recipe-api';
import { PAGE_SIZES, RecipeListParams } from '../data/recipe-list-params';
import { MealPlanForm } from '../ui/meal-plan-form';

const TAB = '/stravovani/plany';

/** Creates a meal plan, or edits the one from the address. */
@Component({
  selector: 'doma-meal-plan-edit',
  imports: [EmptyState, ErrorState, MatButton, MealPlanForm, RouterLink, Skeleton],
  template: `
    <h1 class="pr-14 md:pr-0">
      {{ mealPlanId() ? 'Upravit stravovací plán' : 'Nový stravovací plán' }}
    </h1>
    <div class="mt-4">
      @if (isReady()) {
        <doma-meal-plan-form
          [plan]="plan.value()"
          [page]="page.hasValue() ? page.value() : undefined"
          [pageFailed]="!!page.error()"
          [save]="save"
          (turned)="turnTo($event)"
          (retried)="page.reload()"
          (cancelled)="leave()"
        />
      } @else if (isMissing()) {
        <doma-empty-state
          icon="event_note"
          title="Plán už neexistuje"
          text="Nejspíš ho někdo z domácnosti smazal."
        />
        <p class="text-center"><a matButton="filled" [routerLink]="tab">Zpět na plány</a></p>
      } @else if (plan.error()) {
        <doma-error-state title="Plán se nepodařilo načíst" (retry)="plan.reload()" />
      } @else {
        <p class="sr-only" role="status">Načítám plán</p>
        <div class="grid max-w-[720px] gap-6">
          @for (row of [1, 2, 3, 4]; track row) {
            <doma-skeleton class="h-13!" />
          }
        </div>
      }
    </div>
  `,
})
export class MealPlanEdit {
  private readonly api = inject(MealPlanApi);
  private readonly router = inject(Router);
  private readonly location = inject(Location);
  private readonly snackBar = inject(MatSnackBar);

  /** From the address, missing when creating. */
  readonly mealPlanId = input<string>();

  protected readonly tab = TAB;
  protected readonly plan = this.api.plan(this.mealPlanId);
  private readonly params = signal<RecipeListParams>({
    page: 0,
    size: PAGE_SIZES[0],
    sort: 'NAME',
    direction: 'ASC',
  });
  protected readonly page = inject(RecipeApi).list(this.params);
  protected readonly isReady = computed(
    () => !this.mealPlanId() || (this.plan.hasValue() && this.plan.value().editable),
  );
  protected readonly isMissing = computed(() => {
    const error = this.plan.error();
    return error instanceof HttpErrorResponse && error.status === 404;
  });

  constructor() {
    effect(() => {
      if (this.plan.hasValue() && !this.plan.value().editable) {
        void this.openTab();
      }
    });
  }

  protected readonly save = async (request: MealPlanRequest): Promise<void> => {
    const id = this.mealPlanId();
    const saved = await firstValueFrom(id ? this.api.update(id, request) : this.api.add(request));
    this.snackBar.open(`${saved.name}: ${id ? 'uloženo' : 'vytvořeno'}`, undefined, {
      duration: 5000,
    });
    await this.openTab();
  };

  protected turnTo({ pageIndex, pageSize }: PageEvent): void {
    this.params.update((params) => ({
      ...params,
      page: pageSize === params.size ? pageIndex : 0,
      size: pageSize,
    }));
  }

  /** Goes back, or to the tab when the form was opened directly by its address. */
  protected leave(): void {
    if (this.router.lastSuccessfulNavigation()?.previousNavigation) {
      this.location.back();
    } else {
      void this.openTab();
    }
  }

  private openTab(): Promise<boolean> {
    return this.router.navigate([TAB], { replaceUrl: true });
  }
}
