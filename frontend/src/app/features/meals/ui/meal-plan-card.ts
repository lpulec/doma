import { Component, computed, input, output, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatCheckbox } from '@angular/material/checkbox';
import { RouterLink } from '@angular/router';
import { MealPlan } from '../data/meal-plan-api';

const SHOWN_RECIPES = 5;
const DATE = new Intl.DateTimeFormat('cs', { dateStyle: 'long' });

@Component({
  selector: 'doma-meal-plan-card',
  imports: [MatButton, MatCheckbox, RouterLink],
  template: `
    <div class="head">
      <div class="title">
        <h2>{{ plan().name }}</h2>
        <p class="muted">{{ plan().authorName }}, {{ createdAt() }}</p>
      </div>
      <mat-checkbox
        [checked]="selected()"
        [disabled]="isEmpty() || (disabled() && !selected())"
        [aria-label]="'Vybrat plán ' + plan().name"
        (change)="toggled.emit()"
      />
    </div>

    @if (isEmpty()) {
      <p class="muted">Plán nemá žádné recepty</p>
    } @else {
      <ul>
        @for (recipe of recipes(); track recipe.id) {
          <li>{{ recipe.name }}</li>
        }
      </ul>
      @if (!expanded() && plan().recipes.length > recipes().length) {
        <button matButton type="button" (click)="expanded.set(true)">
          Zobrazit všechny recepty ({{ plan().recipes.length }})
        </button>
      }
    }

    @if (plan().editable) {
      <div class="actions">
        <a matButton="outlined" [routerLink]="[plan().id, 'upravit']">Upravit</a>
        <button matButton type="button" (click)="removed.emit()">Smazat</button>
      </div>
    }
  `,
  host: { '[class.selected]': 'selected()' },
  styles: `
    :host {
      display: grid;
      align-content: start;
      justify-items: start;
      gap: 10px;
      padding: 16px;
      border: 1px solid var(--mat-sys-outline-variant);
      border-radius: var(--doma-shape-card);
      background: var(--mat-sys-surface-container-low);
    }
    :host(.selected) {
      border-color: var(--mat-sys-primary);
      background: var(--mat-sys-secondary-container);
    }
    .head {
      display: flex;
      justify-content: space-between;
      gap: 8px;
      width: 100%;
    }
    .title {
      min-width: 0;
      overflow-wrap: anywhere;
    }
    h2 {
      font-size: 1.125rem;
      font-weight: 700;
    }
    .muted {
      font-size: 0.875rem;
      color: var(--mat-sys-on-surface-variant);
    }
    mat-checkbox {
      margin: -4px -4px 0 0;
    }
    ul {
      padding-left: 20px;
      list-style: disc;
      overflow-wrap: anywhere;
    }
    .actions {
      display: flex;
      gap: 8px;
    }
  `,
})
export class MealPlanCard {
  readonly plan = input.required<MealPlan>();
  readonly selected = input(false);
  /** No more plans can be chosen. */
  readonly disabled = input(false);
  readonly toggled = output();
  readonly removed = output();

  protected readonly expanded = signal(false);
  protected readonly isEmpty = computed(() => this.plan().recipes.length === 0);
  protected readonly recipes = computed(() =>
    this.expanded() ? this.plan().recipes : this.plan().recipes.slice(0, SHOWN_RECIPES),
  );
  protected readonly createdAt = computed(() => DATE.format(new Date(this.plan().createdAt)));
}
