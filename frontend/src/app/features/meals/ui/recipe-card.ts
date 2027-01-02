import { Component, computed, input, output } from '@angular/core';
import { MatCheckbox } from '@angular/material/checkbox';
import { RouterLink } from '@angular/router';
import { portionCount } from '../data/plural';
import { RecipeSummary } from '../data/recipe-api';
import { DifficultyMark } from './difficulty-mark';
import { RatingSummary } from './rating-summary';

const SHOWN_LABELS = 2;

/** The link in the name covers the whole card. */
@Component({
  selector: 'doma-recipe-card',
  imports: [DifficultyMark, MatCheckbox, RatingSummary, RouterLink],
  template: `
    <doma-rating-summary [rating]="recipe().rating" />
    <div class="text">
      <h2>
        <a [routerLink]="recipe().id" queryParamsHandling="preserve">{{ recipe().name }}</a>
      </h2>
      <p class="meta">
        <doma-difficulty-mark [difficulty]="recipe().difficulty" />
        <span class="portions">
          <span class="material-symbols-outlined" aria-hidden="true">restaurant</span>
          {{ portions() }}
        </span>
      </p>
      @if (labels().length > 0) {
        <p class="labels">
          @for (label of labels(); track label) {
            <span class="label">{{ label }}</span>
          }
          @if (hiddenLabels() > 0) {
            <span class="more">
              <span aria-hidden="true">+{{ hiddenLabels() }}</span>
              <span class="sr-only">a další štítky: {{ hiddenLabels() }}</span>
            </span>
          }
        </p>
      }
    </div>
    <mat-checkbox
      [checked]="selected()"
      [disabled]="disabled() && !selected()"
      [aria-label]="'Vybrat recept ' + recipe().name"
      (change)="toggled.emit()"
    />
  `,
  host: { '[class.selected]': 'selected()' },
  styles: `
    :host {
      position: relative;
      display: flex;
      align-items: center;
      gap: 16px;
      min-height: 102px;
      padding: 12px 8px 12px 12px;
      border: 1px solid var(--mat-sys-outline-variant);
      border-radius: var(--doma-shape-card);
      background: var(--mat-sys-surface-container-low);
    }
    :host(:hover) {
      border-color: var(--mat-sys-outline);
    }
    :host(.selected) {
      border-color: var(--mat-sys-primary);
      background: var(--mat-sys-secondary-container);
    }
    mat-checkbox {
      position: relative;
      z-index: 1;
    }
    .text {
      flex: 1;
      min-width: 0;
    }
    h2 {
      overflow: hidden;
      font-size: 1.125rem;
      font-weight: 700;
      line-height: 1.25;
      letter-spacing: -0.01em;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
    a::after {
      content: '';
      position: absolute;
      inset: 0;
      border-radius: inherit;
    }
    a:focus-visible {
      outline: none;
    }
    :host(:has(a:focus-visible)) {
      outline: 2px solid var(--mat-sys-primary);
      outline-offset: 2px;
    }
    .meta {
      display: flex;
      gap: 14px;
      margin-top: 3px;
      font-size: 0.9375rem;
      line-height: 1.35;
      color: var(--mat-sys-on-surface-variant);
    }
    .portions {
      display: inline-flex;
      align-items: center;
      gap: 7px;
      white-space: nowrap;
    }
    .portions .material-symbols-outlined {
      font-size: 1.1875rem;
    }
    .labels {
      display: flex;
      gap: 6px;
      margin-top: 7px;
      font-size: 0.875rem;
      line-height: 1.4;
    }
    .label {
      overflow: hidden;
      padding: 2px 10px;
      border-radius: 9px;
      font-weight: 500;
      text-overflow: ellipsis;
      white-space: nowrap;
      background: var(--mat-sys-secondary-container);
      color: var(--mat-sys-on-secondary-container);
    }
    .more {
      flex: none;
      padding: 2px;
      color: var(--mat-sys-on-surface-variant);
    }
  `,
})
export class RecipeCard {
  readonly recipe = input.required<RecipeSummary>();
  readonly selected = input(false);
  /** No more recipes can be chosen. */
  readonly disabled = input(false);
  readonly toggled = output();

  protected readonly portions = computed(() => portionCount(this.recipe().portions));
  protected readonly labels = computed(() => this.recipe().labels.slice(0, SHOWN_LABELS));
  protected readonly hiddenLabels = computed(
    () => this.recipe().labels.length - this.labels().length,
  );
}
