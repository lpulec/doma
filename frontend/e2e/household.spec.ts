import { expect, Page, test } from '@playwright/test';
import { DESKTOP, openHousehold, PHONE, signIn } from './app';

const row = (page: Page, name: string) => page.getByRole('listitem').filter({ hasText: name });

async function choose(page: Page, member: string, action: string): Promise<void> {
  await page.getByRole('button', { name: `Možnosti: ${member}` }).click();
  await page.getByRole('menuitem', { name: action }).click();
}

for (const size of [PHONE, DESKTOP]) {
  test(`an administrator manages members at ${size.width} px`, async ({ page }) => {
    await page.setViewportSize(size);
    await openHousehold(page, 'spravce');
    await expect(page.getByText('5 členů domácnosti')).toBeVisible();

    await page.getByRole('button', { name: 'Přidat člena' }).click();
    const form = page.getByRole('dialog');
    await form.getByLabel('Jméno').fill('Karel Novák');
    await form.getByLabel('E-mail pro přihlášení').fill('clen@example.com');
    await form.getByRole('button', { name: 'Přidat člena' }).click();
    await expect(form.getByText('Tento e-mail už má jiný člen domácnosti.')).toBeVisible();
    await form.getByLabel('E-mail pro přihlášení').fill('karel@example.com');
    await form.getByRole('button', { name: 'Přidat člena' }).click();
    await expect(form).toBeHidden();
    await expect(row(page, 'Karel Novák')).toContainText('pozvánka čeká');

    await choose(page, 'Karel Novák', 'Upravit');
    await form.getByLabel('Jméno').fill('Karel Novák mladší');
    await form.getByRole('radio', { name: 'Správce' }).click();
    await form.getByRole('button', { name: 'Uložit' }).click();
    await expect(row(page, 'Karel Novák mladší')).toContainText('Správce');

    await choose(page, 'Karel Novák mladší', 'Odebrat');
    await page.getByRole('dialog').getByRole('button', { name: 'Odebrat' }).click();
    await expect(row(page, 'Karel Novák mladší')).toHaveCount(0);
  });
}

test('a member sees no actions', async ({ page }) => {
  await openHousehold(page, 'clen');
  await expect(row(page, 'Tomáš Novák')).toContainText('(vy)');
  await expect(page.getByRole('button', { name: /Přidat člena|Možnosti/ })).toHaveCount(0);
});

test('the last administrator cannot be removed', async ({ page }) => {
  await openHousehold(page, 'spravce');
  await choose(page, 'Petra Nováková', 'Odebrat');
  await page.getByRole('dialog').getByRole('button', { name: 'Odebrat' }).click();
  await expect(page.getByText(/aspoň jednoho správce/)).toBeVisible();
  await expect(row(page, 'Petra Nováková')).toBeVisible();
});

test('an administrator who gives up the role loses the actions', async ({ page }) => {
  await openHousehold(page, 'spravce');
  await choose(page, 'Tomáš Novák', 'Upravit');
  await page.getByRole('radio', { name: 'Správce' }).click();
  await page.getByRole('button', { name: 'Uložit' }).click();
  await expect(row(page, 'Tomáš Novák')).toContainText('Správce');

  await choose(page, 'Petra Nováková', 'Upravit');
  await page.getByRole('radio', { name: 'Člen' }).click();
  await page.getByRole('button', { name: 'Uložit' }).click();
  await expect(page.getByRole('button', { name: /Přidat člena|Možnosti/ })).toHaveCount(0);
});

test('a failed load offers a retry', async ({ page }) => {
  await signIn(page, 'chyba');
  await page.getByRole('link', { name: 'Domácnost' }).click();
  await expect(page.getByRole('alert')).toContainText('Členy se nepodařilo načíst');
  await expect(page.getByRole('button', { name: 'Zkusit znovu' })).toBeVisible();
});
