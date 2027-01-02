import {
  afterNextRender,
  Component,
  computed,
  inject,
  Injector,
  input,
  linkedSignal,
  output,
} from '@angular/core';
import {
  applyEach,
  FieldTree,
  form,
  FormField,
  FormRoot,
  maxLength,
  required,
  validate,
} from '@angular/forms/signals';
import { MatButton } from '@angular/material/button';
import { MatButtonToggle, MatButtonToggleGroup } from '@angular/material/button-toggle';
import { MatError, MatFormField } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { toSubmissionErrors } from '../../../core/http/submission-errors';
import {
  emptyIngredient,
  ingredientRules,
  invalid,
  isBlank,
  tooLong,
} from '../../../shared/ingredients/ingredient-draft';
import { IngredientFields } from '../../../shared/ingredients/ingredient-fields';
import { DIFFICULTY_LABELS } from '../data/difficulty';
import { Difficulty, Recipe, RecipeRequest } from '../data/recipe-api';
import { RecipeDraft, toDraft, toRequest } from '../data/recipe-draft';
import { DifficultyMark } from './difficulty-mark';
import { LabelInput } from './label-input';

const MAX_PORTIONS = 100;
const MAX_LABELS = 20;
const MAX_INGREDIENTS = 100;
const MAX_TEXT = 10_000;

/** Adds or edits a recipe. `save` is expected to leave the page, its failure is shown here. */
@Component({
  selector: 'doma-recipe-form',
  imports: [
    DifficultyMark,
    FormField,
    FormRoot,
    IngredientFields,
    LabelInput,
    MatButton,
    MatButtonToggle,
    MatButtonToggleGroup,
    MatError,
    MatFormField,
    MatInput,
  ],
  template: `
    <form [formRoot]="form">
      <label for="recipeName">Název</label>
      <mat-form-field appearance="outline" subscriptSizing="dynamic">
        <input matInput id="recipeName" autocomplete="off" [formField]="form.name" />
        <mat-error>{{ form.name().errors()[0]?.message }}</mat-error>
      </mat-form-field>

      <label for="recipePortions">Počet porcí</label>
      <mat-form-field class="max-w-40" appearance="outline" subscriptSizing="dynamic">
        <input
          matInput
          id="recipePortions"
          inputmode="numeric"
          autocomplete="off"
          [formField]="form.portions"
        />
        <mat-error>{{ form.portions().errors()[0]?.message }}</mat-error>
      </mat-form-field>

      <span class="label" id="difficultyLabel">Náročnost přípravy</span>
      <mat-button-toggle-group
        class="max-w-md"
        aria-labelledby="difficultyLabel"
        aria-describedby="difficultyError"
        hideSingleSelectionIndicator
        [formField]="form.difficulty"
      >
        @for (difficulty of difficulties; track difficulty) {
          <mat-button-toggle [value]="difficulty">
            <doma-difficulty-mark [difficulty]="difficulty" />
          </mat-button-toggle>
        }
      </mat-button-toggle-group>
      <p class="error small" id="difficultyError">
        @if (form.difficulty().touched()) {
          {{ form.difficulty().errors()[0]?.message }}
        }
      </p>

      <label for="recipeLabels">Štítky <span class="optional">(nepovinné)</span></label>
      <doma-label-input
        inputId="recipeLabels"
        [known]="knownLabels()"
        [maxLabelLength]="30"
        [formField]="form.labels"
      />

      <fieldset class="ingredients">
        <legend class="label">Ingredience</legend>
        <!-- A field stays the same object for its row. Reading a removed one, even its ID, fails. -->
        @for (row of form.ingredients; track row; let index = $index) {
          <doma-ingredient-fields
            role="group"
            [attr.aria-label]="'Ingredience ' + (index + 1)"
            [field]="row"
            [units]="offeredUnits()"
            [removeLabel]="'Odebrat ingredienci ' + (row.name().value() || index + 1)"
            (removed)="removeIngredient(index)"
          />
        }
        @if (form.ingredients().errors()[0]?.message; as message) {
          <p class="error small" role="alert">{{ message }}</p>
        }
        <button
          matButton="outlined"
          type="button"
          [disabled]="model().ingredients.length >= maxIngredients"
          (click)="addIngredient()"
        >
          <span class="material-symbols-outlined mr-2" aria-hidden="true">add</span>
          Přidat ingredienci
        </button>
      </fieldset>

      <label for="recipeInstructions">
        Postup přípravy <span class="optional">(nepovinný)</span>
      </label>
      <mat-form-field appearance="outline" subscriptSizing="dynamic">
        <textarea
          matInput
          id="recipeInstructions"
          rows="8"
          [formField]="form.instructions"
        ></textarea>
        <mat-error>{{ form.instructions().errors()[0]?.message }}</mat-error>
      </mat-form-field>

      <label for="recipeNotes">Poznámky <span class="optional">(nepovinné)</span></label>
      <mat-form-field appearance="outline" subscriptSizing="dynamic">
        <textarea matInput id="recipeNotes" rows="3" [formField]="form.notes"></textarea>
        <mat-error>{{ form.notes().errors()[0]?.message }}</mat-error>
      </mat-form-field>

      @if (formError(); as message) {
        <p class="error" role="alert">{{ message }}</p>
      }
      <div class="actions">
        <button matButton type="button" (click)="cancelled.emit()">Zrušit</button>
        <button matButton="filled" type="submit" [disabled]="form().submitting()">
          {{ recipe() ? 'Uložit' : 'Přidat recept' }}
        </button>
      </div>
    </form>
  `,
  styles: `
    form {
      display: grid;
      gap: 6px;
      max-width: 720px;

      /* Lets the fields of an ingredient stand in one row. */
      @media (width >= 768px) {
        container-type: inline-size;
      }
    }
    label,
    .label {
      margin-top: 14px;
      font-size: 0.875rem;
      font-weight: 600;
    }
    .optional {
      font-weight: 400;
      color: var(--mat-sys-on-surface-variant);
    }
    mat-button-toggle-group {
      padding: 4px;
      border: 0;
      background: var(--mat-sys-surface-container-high);
    }
    mat-button-toggle {
      flex: 1;
      border-radius: 12px;
      font-weight: 600;
    }
    .ingredients {
      display: grid;
      justify-items: start;
      gap: 12px;
      margin-top: 14px;
    }
    .ingredients legend {
      margin-bottom: 10px;
    }
    doma-ingredient-fields {
      padding-bottom: 14px;
      border-bottom: 1px solid var(--mat-sys-outline-variant);

      @media (width >= 768px) {
        padding-bottom: 0;
        border-bottom: 0;
      }
    }
    .error {
      color: var(--mat-sys-error);
    }
    .small {
      font-size: 0.8125rem;
    }
    .actions {
      display: flex;
      justify-content: flex-end;
      gap: 8px;
      margin-top: 24px;
    }
  `,
})
export class RecipeForm {
  /** The edited recipe, none when adding a new one. */
  readonly recipe = input<Recipe>();
  readonly knownLabels = input<readonly string[]>([]);
  readonly units = input.required<readonly string[]>();
  readonly save = input.required<(request: RecipeRequest) => Promise<void>>();
  readonly cancelled = output();

  private readonly injector = inject(Injector);

  protected readonly maxIngredients = MAX_INGREDIENTS;
  protected readonly difficulties = Object.keys(DIFFICULTY_LABELS) as Difficulty[];
  protected readonly model = linkedSignal<RecipeDraft>(() => toDraft(this.recipe()));
  protected readonly form = form(
    this.model,
    (path) => {
      required(path.name, { message: 'Vyplňte název receptu.' });
      validate(path.name, ({ value }) => tooLong(value(), 100));
      validate(path.portions, ({ value }) => {
        const portions = /^\d+$/.test(value().trim()) ? Number(value()) : 0;
        return portions >= 1 && portions <= MAX_PORTIONS
          ? undefined
          : invalid(`Vyplňte celé číslo od 1 do ${MAX_PORTIONS}.`);
      });
      required(path.difficulty, { message: 'Vyberte náročnost.' });
      maxLength(path.labels, MAX_LABELS, {
        message: `Recept může mít nejvýše ${MAX_LABELS} štítků.`,
      });
      applyEach(path.ingredients, (row) =>
        ingredientRules(row, {
          units: () => this.units(),
          mayBeBlank: (valueOf) => !valueOf(path.ingredients).every(isBlank),
          nameRequired: 'Vyplňte název ingredience.',
        }),
      );
      validate(path.instructions, ({ value }) => tooLong(value(), MAX_TEXT));
      validate(path.notes, ({ value }) => tooLong(value(), MAX_TEXT));
    },
    {
      submission: {
        action: async () => {
          const draft = this.model();
          if (draft.difficulty === '') {
            return undefined;
          }
          try {
            await this.save()(toRequest(draft, draft.difficulty));
            return undefined;
          } catch (error) {
            return toSubmissionErrors(error, this.serverFields());
          }
        },
        onInvalid: (field) => field().errorSummary()[0]?.fieldTree().focusBoundControl(),
      },
    },
  );

  /** Includes stored units that are no longer allowed, so that the user sees what to replace. */
  protected readonly offeredUnits = computed(() => {
    const stored = (this.recipe()?.ingredients ?? []).flatMap(({ unit }) => (unit ? [unit] : []));
    return [...new Set([...this.units(), ...stored])];
  });
  protected readonly formError = computed(
    () =>
      this.form()
        .errors()
        .find(({ message }) => message)?.message,
  );

  protected addIngredient(): void {
    this.model.update((draft) => ({
      ...draft,
      ingredients: [...draft.ingredients, emptyIngredient()],
    }));
    this.focusIngredient(this.model().ingredients.length - 1);
  }

  protected removeIngredient(index: number): void {
    this.model.update((draft) => {
      const rest = draft.ingredients.filter((_, position) => position !== index);
      return { ...draft, ingredients: rest.length > 0 ? rest : [emptyIngredient()] };
    });
    this.focusIngredient(Math.min(index, this.model().ingredients.length - 1));
  }

  private focusIngredient(index: number): void {
    afterNextRender(() => this.form.ingredients[index]?.name().focusBoundControl(), {
      injector: this.injector,
    });
  }

  /** The server numbers only the ingredients it has received. */
  private serverFields(): Record<string, FieldTree<unknown>> {
    const { name, portions, difficulty, labels, ingredients, instructions, notes } = this.form;
    const sent = this.model().ingredients.flatMap((row, index) => (isBlank(row) ? [] : [index]));
    return {
      name,
      portions,
      difficulty,
      labels,
      ingredients,
      instructions,
      notes,
      ...Object.fromEntries(this.model().labels.map((_, index) => [`labels[${index}]`, labels])),
      ...Object.fromEntries(
        sent.flatMap((rowIndex, index) => {
          const row = ingredients[rowIndex];
          return [
            [`ingredients[${index}].name`, row.name],
            [`ingredients[${index}].amount`, row.amount],
            [`ingredients[${index}].unit`, row.unit],
          ];
        }),
      ),
    };
  }
}
