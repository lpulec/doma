import { signal } from '@angular/core';
import { offeredName } from './create-shopping-list';
import { Selection } from './recipe-selection';

const recipe = (id: number) => ({ id: String(id), name: `Recept ${id}` });

describe('Selection', () => {
  const owner = signal('petra');
  const create = (max = 3) => new Selection(max, owner);

  beforeEach(() => owner.set('petra'));

  it('keeps what was chosen, whatever page is shown, and takes it back', () => {
    const selection = create();
    selection.toggle(recipe(1));
    selection.toggle(recipe(2));
    selection.toggle(recipe(1));
    expect(selection.ids()).toEqual(['2']);
    expect(selection.names()).toEqual(['Recept 2']);
  });

  it('stops at the limit, but still removes', () => {
    const selection = create(2);
    [1, 2, 3].forEach((id) => selection.toggle(recipe(id)));
    expect(selection.ids()).toEqual(['1', '2']);
    expect(selection.isFull()).toBe(true);
    selection.toggle(recipe(1));
    expect(selection.ids()).toEqual(['2']);
  });

  it('is cleared on request and when its owner changes', () => {
    const selection = create();
    selection.toggle(recipe(1));
    selection.clear();
    expect(selection.count()).toBe(0);
    selection.toggle(recipe(1));
    owner.set('tomas');
    expect(selection.count()).toBe(0);
  });

  it('offers the name of a single choice, otherwise the date', () => {
    const today = new Date(2027, 0, 2);
    expect(offeredName(['Guláš'], today)).toBe('Guláš');
    expect(offeredName(['Guláš', 'Lívance'], today)).toBe('Nákup 2. ledna');
  });
});
