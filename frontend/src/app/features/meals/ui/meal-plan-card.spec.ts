import { inputBinding } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { MealPlan } from '../data/meal-plan-api';
import { MealPlanCard } from './meal-plan-card';

const PLAN: MealPlan = {
  id: '1',
  name: 'Týden',
  recipes: Array.from({ length: 8 }, (_, index) => ({ id: `${index}`, name: `Recept ${index}` })),
  authorName: 'Petra',
  createdAt: '2026-12-01T10:00:00Z',
  editable: true,
};

describe('MealPlanCard', () => {
  async function render(plan: MealPlan): Promise<HTMLElement> {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    const fixture = TestBed.createComponent(MealPlanCard, {
      bindings: [inputBinding('plan', () => plan)],
    });
    await fixture.whenStable();
    return fixture.nativeElement;
  }

  it('offers editing and deleting only when allowed', async () => {
    expect((await render(PLAN)).querySelector('.actions')?.textContent).toMatch(/Upravit\s*Smazat/);
    TestBed.resetTestingModule();
    expect((await render({ ...PLAN, editable: false })).querySelector('.actions')).toBeNull();
  });

  it('shows the first 5 recipes until asked for all', async () => {
    const root = await render(PLAN);
    expect(root.querySelectorAll('li')).toHaveLength(5);
    expect(root.textContent).toContain('Zobrazit všechny recepty (8)');
  });

  it('cannot be selected without recipes', async () => {
    const root = await render({ ...PLAN, recipes: [] });
    expect(root.textContent).toContain('Plán nemá žádné recepty');
    expect(root.querySelector<HTMLInputElement>('input[type=checkbox]')?.disabled).toBe(true);
  });
});
