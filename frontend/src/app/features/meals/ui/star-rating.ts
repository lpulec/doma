import { Component, input, output } from '@angular/core';
import { starCount } from '../data/plural';

const STARS = [1, 2, 3, 4, 5].map((value) => ({ value, label: starCount(value) }));

/** Five stars as native radio buttons, so that they work with the keyboard. */
@Component({
  selector: 'doma-star-rating',
  template: `
    <fieldset>
      <legend>Vaše hodnocení</legend>
      <div class="stars">
        @for (star of stars; track star.value) {
          <label>
            <input
              class="sr-only"
              type="radio"
              name="stars"
              [value]="star.value"
              [checked]="star.value === value()"
              [attr.aria-label]="star.label"
              (change)="rate.emit(star.value)"
            />
            <span
              class="material-symbols-outlined"
              [class.icon-filled]="star.value <= (value() ?? 0)"
              aria-hidden="true"
              >star</span
            >
          </label>
        }
      </div>
    </fieldset>
  `,
  styles: `
    legend {
      font-weight: 600;
    }
    .stars {
      display: flex;
      margin-left: -8px;
    }
    label {
      position: relative;
      display: grid;
      place-items: center;
      width: 44px;
      height: 44px;
      border-radius: var(--doma-shape-control);
      cursor: pointer;
      color: var(--mat-sys-on-surface-variant);
    }
    label:hover {
      background: var(--mat-sys-surface-container-high);
    }
    label:has(:focus-visible) {
      outline: 2px solid var(--mat-sys-primary);
    }
    .material-symbols-outlined {
      font-size: 1.875rem;
    }
    .icon-filled {
      color: var(--doma-star);
    }
  `,
})
export class StarRating {
  /** Nothing when the user has not rated yet. */
  readonly value = input<number>();
  readonly rate = output<number>();

  protected readonly stars = STARS;
}
