import { Component, computed, input } from '@angular/core';
import { DIFFICULTY_LABELS } from '../data/difficulty';
import { Difficulty } from '../data/recipe-api';

/** A coloured dot with a word. The colour is never the only information. */
@Component({
  selector: 'doma-difficulty-mark',
  template: `{{ label() }}`,
  host: { '[class]': 'difficulty()' },
  styles: `
    :host {
      display: inline-flex;
      align-items: center;
      gap: 7px;
      white-space: nowrap;
    }
    :host::before {
      content: '';
      flex: none;
      width: 11px;
      height: 11px;
      border-radius: 50%;
      background: var(--doma-difficulty-low);
    }
    :host(.MEDIUM)::before {
      background: var(--doma-difficulty-medium);
    }
    :host(.HIGH)::before {
      background: var(--doma-difficulty-high);
    }
  `,
})
export class DifficultyMark {
  readonly difficulty = input.required<Difficulty>();

  protected readonly label = computed(() => DIFFICULTY_LABELS[this.difficulty()]);
}
