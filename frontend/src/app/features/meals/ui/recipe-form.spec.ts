import { HttpErrorResponse } from '@angular/common/http';
import { inputBinding } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Recipe, RecipeRequest } from '../data/recipe-api';
import { RecipeForm } from './recipe-form';

const RECIPE: Recipe = {
  id: '1',
  name: 'Lívance',
  portions: 4,
  difficulty: 'LOW',
  labels: ['Snídaně'],
  ingredients: [{ name: 'Mléko', amount: 0.5, unit: 'l' }, { name: 'Sůl' }],
  authorName: 'Petra',
  createdAt: '2026-12-01T10:00:00Z',
  rating: { count: 0 },
  editable: true,
};

describe('RecipeForm', () => {
  const save = vi.fn<(request: RecipeRequest) => Promise<void>>();
  let fixture: ComponentFixture<RecipeForm>;
  let root: HTMLElement;

  async function render(recipe?: Recipe, units: string[] = ['g', 'l']): Promise<void> {
    fixture = TestBed.createComponent(RecipeForm, {
      bindings: [
        inputBinding('recipe', () => recipe),
        inputBinding('units', () => units),
        inputBinding('save', () => save),
      ],
    });
    root = fixture.nativeElement;
    await fixture.whenStable();
  }

  const rows = () => [...root.querySelectorAll<HTMLElement>('.ingredient')];
  const errors = () =>
    [...root.querySelectorAll('mat-error, .error')]
      .map((error) => error.textContent?.trim())
      .filter(Boolean);

  function type(element: HTMLInputElement | null | undefined, value: string): void {
    if (!element) {
      throw new Error('Missing input');
    }
    element.value = value;
    element.dispatchEvent(new Event('input'));
  }

  const typeIn = (row: number, field: number, value: string) =>
    type(rows()[row]?.querySelectorAll('input')[field], value);

  async function click(text: string): Promise<void> {
    const buttons = [...root.querySelectorAll<HTMLElement>('button')];
    buttons
      .find((button) => (button.ariaLabel ?? button.textContent ?? '').includes(text))
      ?.click();
    await fixture.whenStable();
  }

  async function submit(): Promise<void> {
    root.querySelector('form')?.dispatchEvent(new Event('submit', { cancelable: true }));
    await fixture.whenStable();
  }

  beforeEach(() => {
    vi.resetAllMocks();
    save.mockResolvedValue();
  });

  it('asks for everything required', async () => {
    await render();
    await submit();
    expect(save).not.toHaveBeenCalled();
    expect(errors()).toEqual([
      'Vyplňte název receptu.',
      'Vyplňte celé číslo od 1 do 100.',
      'Vyberte náročnost.',
      'Vyplňte název ingredience.',
    ]);
  });

  it('sends a new recipe without blank rows and optional parts', async () => {
    await render();
    type(root.querySelector<HTMLInputElement>('#recipeName'), ' Kaše ');
    type(root.querySelector<HTMLInputElement>('#recipePortions'), '2');
    await click('Střední');
    typeIn(0, 0, 'Vločky');
    typeIn(0, 1, '1,5');
    await click('Přidat ingredienci');
    await submit();
    expect(save).toHaveBeenCalledWith({
      name: 'Kaše',
      portions: 2,
      difficulty: 'MEDIUM',
      labels: [],
      ingredients: [{ name: 'Vločky', amount: 1.5 }],
    });
  });

  it('sends an unchanged recipe as it was', async () => {
    await render(RECIPE);
    await submit();
    expect(save).toHaveBeenCalledWith({
      name: 'Lívance',
      portions: 4,
      difficulty: 'LOW',
      labels: ['Snídaně'],
      ingredients: [{ name: 'Mléko', amount: 0.5, unit: 'l' }, { name: 'Sůl' }],
    });
  });

  it('requires an amount for a unit', async () => {
    await render(RECIPE);
    typeIn(0, 1, '');
    await submit();
    expect(save).not.toHaveBeenCalled();
    expect(errors()).toEqual(['K jednotce vyplňte množství.']);
  });

  it('makes the user replace a unit that is no longer offered', async () => {
    await render(RECIPE, ['g']);
    expect(rows()[0]?.textContent).toContain('l');
    await submit();
    expect(save).not.toHaveBeenCalled();
    expect(errors()).toEqual(['Tahle jednotka už není v nabídce. Vyberte jinou.']);
  });

  it('removes a row and always keeps one', async () => {
    await render(RECIPE);
    await click('Odebrat ingredienci Mléko');
    expect(rows()).toHaveLength(1);
    await click('Odebrat ingredienci Sůl');
    expect(rows()).toHaveLength(1);
    expect(rows()[0]?.querySelector('input')?.value).toBe('');
  });

  it('shows a server error at the right row, although blank rows are not sent', async () => {
    save.mockRejectedValue(
      new HttpErrorResponse({
        status: 400,
        error: {
          code: 'VALIDATION_FAILED',
          errors: [{ field: 'ingredients[1].amount', code: 'OUT_OF_RANGE' }],
        },
      }),
    );
    await render({ ...RECIPE, ingredients: [{ name: 'Mléko' }, { name: 'X' }, { name: 'Sůl' }] });
    typeIn(1, 0, '');
    await submit();
    expect(save).toHaveBeenCalledOnce();
    expect(rows().map((row) => row.querySelectorAll('mat-error').length)).toEqual([0, 0, 1]);
  });
});
