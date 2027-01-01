import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { inputBinding, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Session } from '../../../core/auth/session';
import { Recipe } from '../data/recipe-api';
import { RecipeDetail } from './recipe-detail';

const URL = '/api/households/h/recipes/1';
const RECIPE: Recipe = {
  id: '1',
  name: 'Lívance',
  portions: 4,
  difficulty: 'LOW',
  labels: [],
  ingredients: [{ name: 'Mléko', amount: 0.5, unit: 'l' }],
  authorName: 'Petra',
  createdAt: '2026-12-01T10:00:00Z',
  rating: { average: 2, count: 1, own: 2 },
  editable: true,
};

describe('RecipeDetail', () => {
  let http: HttpTestingController;
  let fixture: ComponentFixture<RecipeDetail>;
  let root: HTMLElement;

  async function settle(): Promise<void> {
    await new Promise((resolve) => setTimeout(resolve));
    await fixture.whenStable();
  }

  async function render(recipe: Recipe): Promise<void> {
    fixture = TestBed.createComponent(RecipeDetail, {
      bindings: [inputBinding('recipeId', () => recipe.id)],
    });
    root = fixture.nativeElement;
    TestBed.tick();
    http.expectOne(URL).flush(recipe);
    await settle();
  }

  const stars = () => [...root.querySelectorAll<HTMLInputElement>('input[type=radio]')];
  const chosen = () => stars().find((star) => star.checked)?.value;
  const rate = (value: number) => stars()[value - 1]?.click();

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: Session, useValue: { householdId: signal('h') } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('offers editing and deleting only when allowed', async () => {
    await render(RECIPE);
    expect(root.textContent).toMatch(/Upravit\s*Smazat/);
    await render({ ...RECIPE, editable: false });
    expect(root.textContent).not.toMatch(/Upravit|Smazat/);
  });

  it('leaves out missing optional parts', async () => {
    await render(RECIPE);
    expect(root.textContent).toContain('0,5 l');
    expect(root.textContent).not.toMatch(/Postup|Poznámky/);
  });

  it('updates the average from the response', async () => {
    await render(RECIPE);
    rate(4);
    http.expectOne(`${URL}/rating`).flush({ average: 4, count: 1, own: 4 });
    await settle();
    expect(chosen()).toBe('4');
    expect(root.querySelector('doma-rating-summary')?.textContent).toContain('4,0');
  });

  it('returns the previous rating when saving fails', async () => {
    await render(RECIPE);
    rate(5);
    await fixture.whenStable();
    expect(chosen()).toBe('5');
    http.expectOne(`${URL}/rating`).flush(null, { status: 500, statusText: 'Error' });
    await settle();
    expect(chosen()).toBe('2');
  });

  it('sends the last choice after the one being saved', async () => {
    await render(RECIPE);
    rate(3);
    rate(4);
    rate(5);
    http.expectOne(`${URL}/rating`).flush({ average: 3, count: 1, own: 3 });
    await settle();
    expect(chosen()).toBe('5');
    const second = http.expectOne(`${URL}/rating`);
    expect(second.request.body).toEqual({ stars: 5 });
    second.flush({ average: 5, count: 1, own: 5 });
    await settle();
    expect(chosen()).toBe('5');
  });
});
