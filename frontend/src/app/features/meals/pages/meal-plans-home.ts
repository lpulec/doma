import { Component, computed, DestroyRef, inject } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ActivatedRoute, Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { leaveWhenHouseholdIsLost } from '../../../core/auth/household-access';
import { PageActionSlot } from '../../../core/layout/page-action';
import { isCommonError, problemText } from '../../../core/http/problem';
import { ConfirmData, ConfirmDialog } from '../../../shared/ui/confirm-dialog';
import { EmptyState } from '../../../shared/ui/empty-state';
import { ErrorState } from '../../../shared/ui/error-state';
import { Skeleton } from '../../../shared/ui/skeleton';
import { CreateShoppingList } from '../data/create-shopping-list';
import { MealPlan, MealPlanApi } from '../data/meal-plan-api';
import { shoppingListCreator } from '../data/open-shopping-list-dialog';
import { MAX_MEAL_PLANS, Selection } from '../data/recipe-selection';
import { MealPlanCard } from '../ui/meal-plan-card';
import { SelectionBar } from '../ui/selection-bar';

@Component({
  selector: 'doma-meal-plans-home',
  imports: [EmptyState, ErrorState, MealPlanCard, SelectionBar, Skeleton],
  template: `
    @if (plans.hasValue()) {
      @if (items().length === 0) {
        <doma-empty-state
          class="mt-8 md:mt-16"
          icon="event_note"
          title="Zatím tu není žádný stravovací plán"
          text="Plány uvidí celá vaše domácnost."
        />
      } @else {
        <ul class="cards">
          @for (plan of items(); track plan.id) {
            <li>
              <doma-meal-plan-card
                [plan]="plan"
                [selected]="selection.has(plan.id)"
                [disabled]="selection.isFull()"
                (toggled)="selection.toggle(plan)"
                (removed)="remove(plan)"
              />
            </li>
          }
        </ul>
      }
    } @else if (plans.error()) {
      <doma-error-state title="Plány se nepodařilo načíst" (retry)="plans.reload()" />
    } @else {
      <p class="sr-only" role="status">Načítám stravovací plány</p>
      <div class="cards">
        @for (card of [1, 2, 3, 4]; track card) {
          <doma-skeleton class="h-40!" />
        }
      </div>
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
      margin-top: 16px;

      @media (width >= 900px) {
        grid-template-columns: repeat(2, minmax(0, 1fr));
      }
    }
    li {
      display: grid;
    }
  `,
})
export class MealPlansHome {
  private readonly api = inject(MealPlanApi);
  private readonly lists = inject(CreateShoppingList);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  private readonly openListDialog = shoppingListCreator();

  protected readonly plans = this.api.list();
  protected readonly items = computed(() =>
    this.plans.hasValue() ? this.plans.value().items : [],
  );
  protected readonly selection = new Selection(MAX_MEAL_PLANS);
  protected readonly limit = `Najednou jde vybrat nejvýše ${MAX_MEAL_PLANS} plánů`;

  constructor() {
    const router = inject(Router);
    const route = inject(ActivatedRoute);
    const slot = inject(PageActionSlot);
    slot.set({
      icon: 'add',
      label: 'Vytvořit plán',
      run: () => void router.navigate(['novy'], { relativeTo: route }),
    });
    inject(DestroyRef).onDestroy(() => slot.clear());
    leaveWhenHouseholdIsLost(() => this.plans.error());
  }

  protected createList(): Promise<void> {
    return this.openListDialog({
      selection: this.selection,
      field: 'mealPlanIds',
      create: (name, mealPlanIds) => this.lists.fromMealPlans({ name, mealPlanIds }),
      removedText: (name) => `Plán ${name} už nejde použít, odebrali jsme ho z výběru.`,
      reload: () => this.plans.reload(),
    });
  }

  protected async remove(plan: MealPlan): Promise<void> {
    const data: ConfirmData = {
      title: `Smazat plán ${plan.name}?`,
      text: 'Recepty ani nákupní seznamy se nesmažou. Nejde to vrátit zpět.',
      action: 'Smazat',
    };
    const dialog = this.dialog.open<ConfirmDialog, ConfirmData, boolean>(ConfirmDialog, { data });
    if (!(await firstValueFrom(dialog.afterClosed()))) {
      return;
    }
    try {
      await firstValueFrom(this.api.remove(plan.id));
      this.selection.remove(plan.id);
      this.announce(`${plan.name}: smazáno`);
    } catch (error) {
      if (!isCommonError(error)) {
        this.announce(problemText(error));
      }
    }
    this.plans.reload();
  }

  private announce(message: string): void {
    this.snackBar.open(message, undefined, { duration: 5000 });
  }
}
