import { Component, computed, input } from '@angular/core';
import { RatingSummaryData } from '../data/recipe-api';

const FORMAT = new Intl.NumberFormat('cs', { minimumFractionDigits: 1, maximumFractionDigits: 1 });

/** The average and the number of ratings in an arch, an empty one when nobody has rated. */
@Component({
  selector: 'doma-rating-summary',
  template: `
    @if (average(); as average) {
      <span class="sr-only">Hodnocení</span>
      <strong>{{ average }}</strong>
      <small>
        <span class="material-symbols-outlined icon-filled" aria-hidden="true">star</span>
        ({{ rating().count }})
      </small>
    } @else {
      <span class="material-symbols-outlined" aria-hidden="true">star</span>
      <span class="sr-only">Zatím nehodnoceno</span>
    }
  `,
  host: { '[class.unrated]': '!average()' },
  styles: `
    :host {
      display: flex;
      flex: none;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      width: 64px;
      height: 76px;
      padding-top: 6px;
      border-radius: var(--doma-shape-tall-arch);
      line-height: 1.1;
      background: var(--mat-sys-tertiary-container);
      color: var(--mat-sys-on-tertiary-container);
    }
    :host(.unrated) {
      border: 1.5px dashed var(--mat-sys-outline);
      background: none;
      color: var(--mat-sys-on-surface-variant);
    }
    strong {
      font-size: 1.375rem;
      font-weight: 700;
      letter-spacing: -0.02em;
    }
    small {
      display: flex;
      align-items: center;
      gap: 2px;
      margin-top: 2px;
      font-size: 0.875rem;
    }
    small .material-symbols-outlined {
      font-size: 0.9375rem;
    }
  `,
})
export class RatingSummary {
  readonly rating = input.required<RatingSummaryData>();

  protected readonly average = computed(() => {
    const { average } = this.rating();
    return average === undefined ? undefined : FORMAT.format(average);
  });
}
