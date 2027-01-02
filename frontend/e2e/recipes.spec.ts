import { expect, Locator, Page, test } from '@playwright/test';
import { DESKTOP, PHONE, signIn } from './app';

const cards = (page: Page) => page.locator('doma-recipe-card');
const recipe = (page: Page, name: string) => page.getByRole('link', { name, exact: true });
const ingredient = (page: Page, order: number) =>
  page.getByRole('group', { name: `Ingredience ${order}`, exact: true });

/** Material covers the select with its label or touch target, which pass the click on. */
async function choose(select: Locator, name: string): Promise<void> {
  // The menu closed last may still be fading out.
  await expect(select.page().locator('.cdk-overlay-backdrop')).toHaveCount(0);
  await select.click({ force: true });
  await select.page().getByRole('option', { name, exact: true }).click();
}

async function openRecipes(page: Page, account: string): Promise<void> {
  await signIn(page, account);
  await expect(cards(page)).toHaveCount(12);
}

async function sortBy(page: Page, name: string): Promise<void> {
  await page.getByRole('combobox', { name: 'Řadit podle' }).click();
  await page.getByRole('option', { name }).click();
}

for (const size of [PHONE, DESKTOP]) {
  test.describe(`at ${size.width} px`, () => {
    test.use({ viewport: size });

    test('a member adds, edits and deletes a recipe', async ({ page }) => {
      await openRecipes(page, 'clen');
      await page.getByRole('button', { name: 'Přidat recept' }).click();
      await expect(page).toHaveTitle('Nový recept');

      await page.getByRole('button', { name: 'Přidat recept' }).click();
      await expect(page.getByText('Vyplňte název receptu.')).toBeVisible();
      await expect(page.getByText('Vyberte náročnost.')).toBeVisible();
      await expect(page.getByText('Vyplňte název ingredience.')).toBeVisible();
      await expect(page.getByLabel('Název', { exact: true })).toBeFocused();

      await page.getByLabel('Název', { exact: true }).fill('Zelňačka');
      await page.getByLabel('Počet porcí').fill('6');
      await page.getByRole('radio', { name: 'Střední' }).click();
      const labels = page.getByRole('combobox', { name: 'Štítky' });
      await labels.pressSequentially('Zimní');
      await labels.press('Enter');
      await labels.pressSequentially('pol');
      await page.getByRole('option', { name: 'Polévka' }).click();

      await ingredient(page, 1).getByLabel('Název ingredience').fill('Kysané zelí');
      await ingredient(page, 1).getByLabel('Množství').fill('0,5');
      await choose(ingredient(page, 1).getByLabel('Jednotka'), 'kg');
      await page.getByRole('button', { name: 'Přidat ingredienci' }).click();
      await expect(ingredient(page, 2).getByLabel('Název ingredience')).toBeFocused();
      await page.keyboard.type('Kmín');
      await page.getByRole('button', { name: 'Přidat recept' }).click();

      await expect(page.getByRole('heading', { name: 'Zelňačka', level: 1 })).toBeVisible();
      await expect(page.getByText('Zelňačka: přidáno')).toBeVisible();
      await expect(page.getByRole('list', { name: 'Štítky' })).toHaveText(/Zimní\s*Polévka/);
      await expect(page.getByText('0,5 kg')).toBeVisible();
      await expect(page.getByText('6 porcí')).toBeVisible();

      await page.getByRole('link', { name: 'Upravit' }).click();
      await page.getByLabel('Název', { exact: true }).fill('Zelňačka s klobásou');
      await page.getByRole('button', { name: 'Uložit' }).click();
      await expect(
        page.getByRole('heading', { name: 'Zelňačka s klobásou', level: 1 }),
      ).toBeVisible();

      // Saving leaves no form behind, so going back leads to the list.
      await page.goBack();
      await expect(recipe(page, 'Zelňačka s klobásou')).toBeVisible();

      // The new label is offered for another recipe.
      await page.getByRole('button', { name: 'Přidat recept' }).click();
      await page.getByRole('combobox', { name: 'Štítky' }).pressSequentially('zim');
      await expect(page.getByRole('option', { name: 'Zimní' })).toBeVisible();
      await page.keyboard.press('Escape');
      await page.getByRole('button', { name: 'Zrušit' }).click();

      await recipe(page, 'Zelňačka s klobásou').click();
      await page.getByRole('button', { name: 'Smazat' }).click();
      await page.getByRole('dialog').getByRole('button', { name: 'Smazat' }).click();
      await expect(page.getByText('Zelňačka s klobásou: smazáno')).toBeVisible();
      await expect(cards(page)).toHaveCount(12);
      await expect(recipe(page, 'Zelňačka s klobásou')).toHaveCount(0);
    });

    test('paging, sorting and returning to the same page', async ({ page }) => {
      await openRecipes(page, 'spravce');
      await expect(page.getByText('1–12 z 30')).toBeVisible();
      await page.getByRole('button', { name: 'Další stránka' }).click();
      await page.getByRole('button', { name: 'Další stránka' }).click();
      await expect(page.getByText('25–30 z 30')).toBeVisible();
      await expect(cards(page)).toHaveCount(6);
      await expect(page).toHaveURL(/strana=3$/);

      await recipe(page, 'Žemlovka').click();
      await expect(page.getByRole('heading', { name: 'Žemlovka', level: 1 })).toBeVisible();
      await page.getByRole('link', { name: 'Zpět na recepty' }).click();
      await expect(page.getByText('25–30 z 30')).toBeVisible();

      await sortBy(page, 'Název');
      await expect(page).toHaveURL(/recepty\?razeni=nazev$/);
      await expect(cards(page).first()).toContainText('Bábovka');
      await page.getByRole('button', { name: /^Řazeno od A do Z/ }).click();
      await expect(cards(page).first()).toContainText('Žemlovka');
      await page.reload();
      await expect(cards(page).first()).toContainText('Žemlovka');

      await sortBy(page, 'Hodnocení');
      await expect(cards(page).first()).toContainText('5,0');
      await choose(page.getByRole('combobox', { name: 'Receptů na stránku' }), '48');
      await expect(cards(page)).toHaveCount(30);
      await expect(cards(page).last()).toContainText('Zatím nehodnoceno');
      await page.getByRole('button', { name: /^Řazeno od nejlepších/ }).click();
      await expect(page).toHaveURL(/smer=vzestupne/);
      await expect(cards(page).last()).toContainText('Zatím nehodnoceno');
    });

    test('a new household has no recipes', async ({ page }) => {
      await page.goto('/');
      await page.getByRole('link', { name: 'Pokračovat přes Google' }).click();
      await page.getByLabel('Název domácnosti').fill('Svobodovi');
      await page.getByLabel('Vaše jméno').fill('Jan Svoboda');
      await page.getByRole('button', { name: 'Založit domácnost' }).click();
      await expect(page.getByText('Zatím tu není žádný recept')).toBeVisible();
      await expect(page.getByRole('button', { name: 'Přidat recept' })).toBeVisible();
    });
  });
}

test('a member may only rate a recipe of someone else', async ({ page }) => {
  await openRecipes(page, 'clen');
  await recipe(page, 'Palačinky').click();
  await expect(page.getByRole('heading', { name: 'Palačinky', level: 1 })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Upravit' })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Smazat' })).toHaveCount(0);

  await page.goto(`${page.url()}/upravit`);
  await expect(page).not.toHaveURL(/upravit/);
  await expect(page.getByRole('heading', { name: 'Palačinky', level: 1 })).toBeVisible();
});

test('rating with the keyboard and changing it', async ({ page }) => {
  await openRecipes(page, 'spravce');
  await recipe(page, 'Čočka na kyselo s vejcem').press('Enter');
  await expect(page.getByText('Zatím nehodnoceno').first()).toBeAttached();
  const summary = page.locator('doma-rating-summary');

  await page.getByRole('radio', { name: '4 hvězdičky' }).press('Space');
  await expect(summary).toContainText('4,0');
  await expect(summary).toContainText('(1)');
  await page.keyboard.press('ArrowLeft');
  await expect(summary).toContainText('3,0');
  await expect(summary).toContainText('(1)');
  await expect(page.getByRole('radio', { name: '3 hvězdičky' })).toBeFocused();

  await page.getByRole('link', { name: 'Zpět na recepty' }).click();
  await expect(cards(page).filter({ hasText: 'Čočka' })).toContainText('3,0');
});

test('paging quickly loses no click', async ({ page }) => {
  await openRecipes(page, 'spravce');
  const next = page.getByRole('button', { name: 'Další stránka' });
  await next.click();
  await next.click({ force: true });
  await expect(page).toHaveURL(/strana=3$/);
});

test('a page after the last one shows the last one', async ({ page }) => {
  await openRecipes(page, 'spravce');
  await page.goto('/stravovani/recepty?strana=9');
  await expect(page.getByText('25–30 z 30')).toBeVisible();
  await expect(page).toHaveURL(/strana=3$/);
});

test('a recipe that no longer exists leads back to the list', async ({ page }) => {
  await openRecipes(page, 'spravce');
  await page.goto('/stravovani/recepty/c4d2e8f0-3333-4c1e-9a10-000000000099');
  await expect(page.getByText('Recept už neexistuje')).toBeVisible();
});

test('a failed load offers a retry', async ({ page }) => {
  await signIn(page, 'chyba');
  await expect(page.getByText('Recepty se nepodařilo načíst')).toBeVisible();
});
