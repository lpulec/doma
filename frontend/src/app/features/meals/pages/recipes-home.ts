import { Component } from '@angular/core';
import { EmptyState } from '../../../shared/ui/empty-state';

@Component({
  selector: 'doma-recipes-home',
  imports: [EmptyState],
  template: `
    <doma-empty-state
      class="mt-8 md:mt-16"
      icon="menu_book"
      title="Zatím tu není žádný recept"
      text="Recepty uvidí celá vaše domácnost."
    />
  `,
})
export class RecipesHome {}
