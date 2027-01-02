import { Component, computed, input } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { ShoppingListSummary } from '../data/shopping-list-api';

const DAY = new Intl.DateTimeFormat('cs', { day: 'numeric' });
const MONTH = new Intl.DateTimeFormat('cs', { month: 'short' });
const DATE = new Intl.DateTimeFormat('cs', { dateStyle: 'long' });

/** A row of the overview. */
@Component({
  selector: 'doma-list-link',
  imports: [RouterLink, RouterLinkActive],
  template: `
    <a [routerLink]="list().id" routerLinkActive="active" ariaCurrentWhenActive="page">
      <span class="date" aria-hidden="true">
        <span class="day">{{ date().day }}</span>
        <span class="month">{{ date().month }}</span>
      </span>
      <span class="detail">
        <span class="name">{{ list().name }}</span>
        <span class="sr-only">, {{ date().full }}, </span>
        <span>{{ list().authorName }}</span>
        @if (list().updatedByName; as name) {
          <span>Poslední úprava: {{ name }}</span>
        }
      </span>
    </a>
  `,
  styles: `
    a {
      display: flex;
      gap: 20px;
      padding: 14px 16px;
      border-radius: var(--doma-shape-control);
    }
    a:hover {
      background: var(--mat-sys-surface-container-high);
    }
    a.active {
      background: var(--mat-sys-secondary-container);
      color: var(--mat-sys-on-secondary-container);
    }
    .date {
      display: grid;
      flex: none;
      align-content: start;
      justify-items: center;
      width: 44px;
      color: var(--mat-sys-primary);
    }
    .day {
      font-size: 1.75rem;
      font-weight: 700;
      line-height: 1.1;
    }
    .month {
      font-size: 0.875rem;
      font-weight: 600;
    }
    .detail {
      display: grid;
      min-width: 0;
      font-size: 0.875rem;
      color: var(--mat-sys-on-surface-variant);
    }
    .name {
      font-size: 1rem;
      font-weight: 700;
      overflow-wrap: anywhere;
      color: var(--mat-sys-on-surface);
    }
  `,
})
export class ListLink {
  readonly list = input.required<ShoppingListSummary>();

  protected readonly date = computed(() => {
    const created = new Date(this.list().createdAt);
    return {
      day: DAY.format(created).replace('.', ''),
      month: MONTH.format(created),
      full: DATE.format(created),
    };
  });
}
