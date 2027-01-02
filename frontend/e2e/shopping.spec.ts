import { expect, Page, test } from '@playwright/test';
import { DESKTOP, PHONE, signIn } from './app';

const lists = (page: Page) => page.locator('doma-list-link');
const remaining = (page: Page) => page.getByRole('list', { name: 'Zbývá koupit' });
const inCart = (page: Page) => page.getByRole('list', { name: 'V košíku' });
const check = (page: Page, name: string) =>
  page.getByRole('checkbox', { name: `V košíku: ${name}`, exact: true });
const row = (page: Page, name: string) =>
  page.getByRole('button', { name: `Upravit položku ${name}`, exact: true });

const openLists = async (page: Page) => {
  await page
    .getByRole('navigation', { name: 'Hlavní navigace' })
    .getByRole('link', { name: 'Nákupní seznamy' })
    .click();
  await expect(page.getByRole('heading', { name: 'Nákupní seznamy' })).toBeVisible();
};

const openList = async (page: Page, name: string) => {
  await lists(page)
    .getByRole('link', { name: new RegExp(`^${name} ?,`) })
    .click();
  await expect(page.getByRole('heading', { name, exact: true })).toBeVisible();
};

const selectRecipe = (page: Page, name: string) =>
  page.getByRole('checkbox', { name: `Vybrat recept ${name}` }).check();

const createFromSelection = async (page: Page, name: string) => {
  await page.getByRole('button', { name: 'Vytvořit nákupní seznam' }).click();
  await page.getByRole('dialog').getByLabel('Název seznamu').fill(name);
  await page.getByRole('dialog').getByRole('button', { name: 'Vytvořit seznam' }).click();
  await expect(page).toHaveURL(/\/nakupni-seznamy$/);
};

const noOverflow = async (page: Page) =>
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    ),
  ).toBe(0);

for (const size of [PHONE, DESKTOP]) {
  test.describe(`at ${size.width} px`, () => {
    test.use({ viewport: size });

    test('a plan from recipes on two pages and a list from it', async ({ page }) => {
      await signIn(page, 'clen');
      await page.getByRole('tab', { name: 'Stravovací plány' }).click();
      await page.getByRole('button', { name: 'Vytvořit plán' }).click();
      await page.getByRole('button', { name: 'Vytvořit plán' }).click();
      await expect(page.getByText('Vyplňte název plánu.')).toBeVisible();
      await expect(page.getByText('Vyberte aspoň jeden recept.')).toBeVisible();

      await page.getByLabel('Název', { exact: true }).fill('Týden 1');
      await page.getByRole('checkbox', { name: 'Bábovka' }).check();
      await page.getByRole('button', { name: 'Další stránka' }).click();
      await page.getByRole('checkbox', { name: 'Lívance' }).check();
      await page.getByRole('button', { name: 'Vytvořit plán' }).click();
      await expect(page.getByText('Týden 1: vytvořeno')).toBeVisible();

      await page.getByRole('checkbox', { name: 'Vybrat plán Týden 1' }).check();
      await createFromSelection(page, 'Nákup z plánu');
      await expect(lists(page).first()).toContainText('Nákup z plánu');
    });

    test('a list from two recipes has a shared ingredient once', async ({ page }) => {
      await signIn(page, 'spravce');
      await selectRecipe(page, 'Palačinky');
      await selectRecipe(page, 'Svíčková na smetaně');
      await expect(page.getByText('Vybráno: 2')).toBeVisible();
      // The selection survives a visit of a recipe.
      await page.getByRole('link', { name: 'Palačinky', exact: true }).click();
      await page.getByRole('link', { name: 'Zpět na recepty' }).click();
      await expect(page.getByText('Vybráno: 2')).toBeVisible();

      await page.getByRole('button', { name: 'Vytvořit nákupní seznam' }).click();
      await expect(page.getByRole('dialog').getByLabel('Název seznamu')).toHaveValue(
        /^Nákup \d+\. \p{L}+$/u,
      );
      await page.getByRole('dialog').getByRole('button', { name: 'Zrušit' }).click();
      await createFromSelection(page, 'Na neděli');
      await openList(page, 'Na neděli');
      await expect(row(page, 'Hladká mouka')).toHaveCount(2);
      await expect(row(page, 'Mrkev')).toHaveCount(1);
      await noOverflow(page);
    });

    test('a list typed by hand', async ({ page }) => {
      await signIn(page, 'spravce');
      await openLists(page);
      await page.getByRole(size === PHONE ? 'button' : 'link', { name: 'Vytvořit seznam' }).click();
      await expect(page).toHaveTitle('Nový nákupní seznam');
      await expect(page.getByLabel('Název seznamu')).toBeFocused();
      await expect(page.getByRole('checkbox')).toHaveCount(0);

      await page.getByRole('button', { name: 'Vytvořit seznam' }).click();
      await expect(page.getByText('Vyplňte název seznamu.')).toBeVisible();
      await expect(page.getByText('Přidejte aspoň jednu položku.')).toBeVisible();

      await page.getByLabel('Název seznamu').fill('Svačina');
      await page.getByLabel('Název položky').fill('Rohlíky');
      await page.getByLabel('Název položky').press('Enter');
      await expect(page.getByLabel('Název položky')).toBeFocused();
      await page.keyboard.type('Sýr');
      await page.getByRole('button', { name: 'Vytvořit seznam' }).click();
      await expect(page).toHaveURL(/\/nakupni-seznamy$/);
      await expect(lists(page).first()).toContainText('Svačina');
    });

    test('checking off, editing and the last update', async ({ page }) => {
      await signIn(page, 'spravce');
      await openLists(page);
      await openList(page, 'Drogerie');
      await check(page, 'Zubní pasta').check();
      await expect(inCart(page)).toContainText('Zubní pasta');
      await expect(check(page, 'Houbičky')).toBeFocused();
      await page.reload();
      await expect(inCart(page)).toContainText('Zubní pasta');
      await check(page, 'Zubní pasta').uncheck();
      await expect(remaining(page).getByRole('listitem').nth(1)).toContainText('Zubní pasta');
      await check(page, 'Houbičky').check();
      await expect(lists(page).filter({ hasText: 'Drogerie' })).not.toContainText('úprava');

      await row(page, 'Prací gel').click();
      await page.getByLabel('Množství').fill('3');
      await page.getByRole('button', { name: 'Odebrat položku Prací gel' }).click();
      await page.getByRole('button', { name: 'Přidat položku' }).click();
      await page.getByLabel('Název položky').fill('Mýdlo');
      await page.getByRole('button', { name: 'Uložit změny' }).click();
      await expect(page.getByRole('button', { name: 'Uložit změny' })).toHaveCount(0);
      await page.reload();
      await expect(row(page, 'Mýdlo')).toBeVisible();
      await expect(row(page, 'Prací gel')).toHaveCount(0);
      await expect(inCart(page)).toContainText('Houbičky');
      if (size === PHONE) {
        await page.getByRole('link', { name: 'Zpět na nákupní seznamy' }).click();
      }
      await expect(lists(page).filter({ hasText: 'Drogerie' })).toContainText(
        'Poslední úprava: Petra Nováková',
      );
    });

    test('unsaved changes are not lost silently', async ({ page }) => {
      await signIn(page, 'spravce');
      await openLists(page);
      await openList(page, 'Drogerie');
      await row(page, 'Houbičky').click();
      await page.getByLabel('Název položky').fill('Hadry');
      if (size === PHONE) {
        await page.getByRole('link', { name: 'Zpět na nákupní seznamy' }).click();
      } else {
        await lists(page)
          .getByRole('link', { name: /^Silvestr ?,/ })
          .click();
      }
      await expect(page.getByRole('dialog')).toContainText('Zahodit změny?');
      await page.getByRole('dialog').getByRole('button', { name: 'Zrušit' }).click();
      await expect(page.getByLabel('Název položky')).toHaveValue('Hadry');
    });

    test('a list of someone else can be deleted, their plan cannot', async ({ page }) => {
      await signIn(page, 'clen');
      await page.getByRole('tab', { name: 'Stravovací plány' }).click();
      const plan = page.locator('doma-meal-plan-card').filter({ hasText: 'Víkend u babičky' });
      await expect(plan).toBeVisible();
      await expect(plan.getByRole('link', { name: 'Upravit' })).toHaveCount(0);
      await expect(plan.getByRole('button', { name: 'Smazat' })).toHaveCount(0);

      await openLists(page);
      await openList(page, 'Drogerie');
      await page.getByRole('button', { name: 'Další akce' }).click();
      await page.getByRole('menuitem', { name: 'Smazat seznam' }).click();
      await page.getByRole('dialog').getByRole('button', { name: 'Smazat' }).click();
      await expect(page.getByText('Drogerie: smazáno')).toBeVisible();
      await expect(lists(page)).toHaveCount(4);
    });

    test('the detail is next to the overview only on a wide screen', async ({ page }) => {
      await signIn(page, 'spravce');
      await openLists(page);
      await noOverflow(page);
      if (size === DESKTOP) {
        await expect(page.getByText('Vyberte seznam')).toBeVisible();
      }
      await openList(page, 'Silvestr');
      await expect(page.getByRole('heading', { name: 'Nákupní seznamy' })).toBeVisible({
        visible: size === DESKTOP,
      });
      await noOverflow(page);
    });

    test('a new household has neither plans nor lists', async ({ page }) => {
      await page.goto('/');
      await page.getByRole('link', { name: 'Pokračovat přes Google' }).click();
      await page.getByLabel('Název domácnosti').fill('Svobodovi');
      await page.getByLabel('Vaše jméno').fill('Jan Svoboda');
      await page.getByRole('button', { name: 'Založit domácnost' }).click();
      await page.getByRole('tab', { name: 'Stravovací plány' }).click();
      await expect(page.getByText('Zatím tu není žádný stravovací plán')).toBeVisible();
      await openLists(page);
      await expect(page.getByText('Zatím tu není žádný nákupní seznam')).toBeVisible();
    });
  });
}
