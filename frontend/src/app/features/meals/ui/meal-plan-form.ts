import { Component, computed, input, linkedSignal, output } from '@angular/core';
import {
  form,
  FormField,
  FormRoot,
  maxLength,
  validate,
  ValidationError,
} from '@angular/forms/signals';
import { MatButton } from '@angular/material/button';
import { MatError, MatFormField } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { PageEvent } from '@angular/material/paginator';
import { toProblem } from '../../../core/http/problem';
import { toSubmissionErrors } from '../../../core/http/submission-errors';
import { invalid, tooLong } from '../../../shared/ingredients/ingredient-draft';
import { MealPlan, MealPlanRecipe, MealPlanRequest } from '../data/meal-plan-api';
import { RecipePage } from '../data/recipe-api';
import { MAX_RECIPES } from '../data/recipe-selection';
import { RecipePicker } from './recipe-picker';

interface PlanDraft {
  readonly name: string;
  readonly recipes: MealPlanRecipe[];
}

/** Creates or edits a plan. `save` is expected to leave the page, its failure is shown here. */
@Component({
  selector: 'doma-meal-plan-form',
  imports: [FormField, FormRoot, MatButton, MatError, MatFormField, MatInput, RecipePicker],
  template: `
    <form [formRoot]="form">
      <label for="planName">Název</label>
      <mat-form-field appearance="outline" subscriptSizing="dynamic">
        <input matInput id="planName" autocomplete="off" [formField]="form.name" />
        <mat-error>{{ form.name().errors()[0]?.message }}</mat-error>
      </mat-form-field>

      <h2>Recepty</h2>
      @if (recipesError(); as message) {
        <p class="error" role="alert">{{ message }}</p>
      }
      <doma-recipe-picker
        [chosen]="model().recipes"
        [page]="page()"
        [failed]="pageFailed()"
        (toggled)="toggle($event)"
        (removed)="remove($event)"
        (turned)="turned.emit($event)"
        (retried)="retried.emit()"
      />

      @if (formError(); as message) {
        <p class="error" role="alert">{{ message }}</p>
      }
      <div class="actions">
        <button matButton type="button" (click)="cancelled.emit()">Zrušit</button>
        <button matButton="filled" type="submit" [disabled]="form().submitting()">
          {{ plan() ? 'Uložit' : 'Vytvořit plán' }}
        </button>
      </div>
    </form>
  `,
  styles: `
    form {
      display: grid;
      gap: 6px;
      max-width: 720px;
    }
    label {
      font-size: 0.875rem;
      font-weight: 600;
    }
    h2 {
      margin-top: 14px;
      font-size: 1.25rem;
      font-weight: 700;
    }
    .error {
      color: var(--mat-sys-error);
    }
    .actions {
      display: flex;
      justify-content: flex-end;
      gap: 8px;
      margin-top: 24px;
    }
  `,
})
export class MealPlanForm {
  /** The edited plan, none when creating a new one. */
  readonly plan = input<MealPlan>();
  readonly page = input<RecipePage>();
  readonly pageFailed = input(false);
  readonly save = input.required<(request: MealPlanRequest) => Promise<void>>();
  readonly turned = output<PageEvent>();
  readonly retried = output();
  readonly cancelled = output();

  protected readonly model = linkedSignal<PlanDraft>(() => ({
    name: this.plan()?.name ?? '',
    recipes: [...(this.plan()?.recipes ?? [])],
  }));
  protected readonly form = form(
    this.model,
    (path) => {
      validate(path.name, ({ value }) =>
        value().trim() ? tooLong(value(), 100) : invalid('Vyplňte název plánu.'),
      );
      validate(path.recipes, ({ value }) =>
        value().length > 0 ? undefined : invalid('Vyberte aspoň jeden recept.'),
      );
      maxLength(path.recipes, MAX_RECIPES, {
        message: `Plán může mít nejvýše ${MAX_RECIPES} receptů.`,
      });
    },
    {
      submission: {
        action: async (): Promise<ValidationError.WithOptionalFieldTree[] | undefined> => {
          const { name, recipes } = this.model();
          try {
            await this.save()({ name: name.trim(), recipeIds: recipes.map(({ id }) => id) });
            return undefined;
          } catch (error) {
            return this.removeDeleted(error, recipes) ?? toSubmissionErrors(error, this.fields());
          }
        },
      },
    },
  );
  protected readonly recipesError = computed(() => {
    const recipes = this.form.recipes();
    return recipes.touched() ? recipes.errors()[0]?.message : undefined;
  });
  protected readonly formError = computed(
    () =>
      this.form()
        .errors()
        .find(({ message }) => message)?.message,
  );

  protected toggle(recipe: MealPlanRecipe): void {
    const chosen = this.model().recipes;
    if (chosen.some(({ id }) => id === recipe.id)) {
      this.remove(recipe.id);
    } else if (chosen.length < MAX_RECIPES) {
      this.model.update((draft) => ({ ...draft, recipes: [...draft.recipes, recipe] }));
    }
  }

  protected remove(recipeId: string): void {
    this.model.update((draft) => ({
      ...draft,
      recipes: draft.recipes.filter(({ id }) => id !== recipeId),
    }));
  }

  /** A recipe deleted while the form was open is named and removed from the chosen ones. */
  private removeDeleted(
    error: unknown,
    sent: readonly MealPlanRecipe[],
  ): ValidationError.WithOptionalFieldTree[] | undefined {
    const index = /^recipeIds\[(\d+)\]$/.exec(toProblem(error)?.errors?.[0]?.field ?? '')?.[1];
    const recipe = index === undefined ? undefined : sent[Number(index)];
    if (!recipe) {
      return undefined;
    }
    this.remove(recipe.id);
    this.retried.emit();
    this.form.recipes().markAsTouched();
    const message = `Recept ${recipe.name} mezitím někdo smazal, z plánu jsme ho odebrali.`;
    return [{ kind: 'server', message, fieldTree: this.form.recipes }];
  }

  private fields() {
    return { name: this.form.name, recipeIds: this.form.recipes };
  }
}
