import { Location } from '@angular/common';
import { Component, computed, effect, inject, input } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { IngredientUnitsApi } from '../../../core/api/ingredient-units';
import { ErrorState } from '../../../shared/ui/error-state';
import { Skeleton } from '../../../shared/ui/skeleton';
import { RecipeApi, RecipeRequest } from '../data/recipe-api';
import { RecipeForm } from '../ui/recipe-form';

const LIST = '/stravovani/recepty';

/** Adds a recipe, or edits the one from the address. */
@Component({
  selector: 'doma-recipe-edit',
  imports: [ErrorState, RecipeForm, Skeleton],
  template: `
    <h1 class="pr-14 md:pr-0">{{ recipeId() ? 'Upravit recept' : 'Nový recept' }}</h1>
    <div class="mt-4">
      @if (isReady()) {
        <doma-recipe-form
          [recipe]="recipe.value()"
          [knownLabels]="knownLabels()"
          [units]="allowedUnits()"
          [save]="save"
          (cancelled)="leave()"
        />
      } @else if (recipe.error() || units.error()) {
        <doma-error-state title="Recept se nepodařilo načíst" (retry)="reload()" />
      } @else {
        <p class="sr-only" role="status">Načítám recept</p>
        <div class="grid max-w-[720px] gap-6">
          @for (row of [1, 2, 3, 4]; track row) {
            <doma-skeleton class="h-13!" />
          }
        </div>
      }
    </div>
  `,
})
export class RecipeEdit {
  private readonly api = inject(RecipeApi);
  private readonly router = inject(Router);
  private readonly location = inject(Location);
  private readonly snackBar = inject(MatSnackBar);

  /** From the address, missing when adding. */
  readonly recipeId = input<string>();

  protected readonly recipe = this.api.recipe(this.recipeId);
  protected readonly units = inject(IngredientUnitsApi).units();
  private readonly labels = this.api.labels();
  protected readonly allowedUnits = computed(() =>
    this.units.hasValue() ? this.units.value().units : [],
  );
  /** Only a help while typing, so the form works even when they cannot be loaded. */
  protected readonly knownLabels = computed(() =>
    this.labels.hasValue() ? this.labels.value().labels : [],
  );
  protected readonly isReady = computed(
    () =>
      this.units.hasValue() &&
      (!this.recipeId() || (this.recipe.hasValue() && this.recipe.value().editable)),
  );

  constructor() {
    effect(() => {
      if (this.recipe.hasValue() && !this.recipe.value().editable) {
        void this.open(this.recipe.value().id);
      }
    });
  }

  protected readonly save = async (request: RecipeRequest): Promise<void> => {
    const id = this.recipeId();
    const saved = await firstValueFrom(id ? this.api.update(id, request) : this.api.add(request));
    this.snackBar.open(`${saved.name}: ${id ? 'uloženo' : 'přidáno'}`, undefined, {
      duration: 5000,
    });
    if (id) {
      this.leave();
    } else {
      await this.open(saved.id);
    }
  };

  /** Goes back, or to the nearest page when the form was opened directly by its address. */
  protected leave(): void {
    if (this.router.lastSuccessfulNavigation()?.previousNavigation) {
      this.location.back();
    } else {
      void this.open(this.recipeId());
    }
  }

  protected reload(): void {
    this.recipe.reload();
    this.units.reload();
  }

  private open(recipeId: string | undefined): Promise<boolean> {
    return this.router.navigate(recipeId ? [LIST, recipeId] : [LIST], {
      queryParamsHandling: 'preserve',
      replaceUrl: true,
    });
  }
}
