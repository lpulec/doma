import { expect, test } from '@playwright/test';
import { signIn } from './app';

test('a protected page leads to the sign-in, sign-out returns there', async ({ page }) => {
  await page.goto('/domacnost');
  await expect(page).toHaveURL(/\/prihlaseni$/);

  await signIn(page, 'clen');
  await expect(page).toHaveURL(/\/stravovani\/recepty$/);
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Stravování' })).toBeVisible();

  await page.getByRole('button', { name: /^Účet/ }).click();
  await page.getByRole('menuitem', { name: 'Odhlásit se' }).click();
  await expect(page).toHaveURL(/\/prihlaseni$/);
  await page.goto('/domacnost');
  await expect(page).toHaveURL(/\/prihlaseni$/);
});

test('a wrong password shows an error', async ({ page }) => {
  await signIn(page, 'spravce', 'spatne');
  await expect(page.getByRole('alert')).toHaveText('Nesprávný e-mail nebo heslo.');
  await expect(page).toHaveURL(/\/prihlaseni$/);
});

test('without password sign-in the page explains how to sign in', async ({ page }) => {
  await page.route('**/api/auth/methods', (route) =>
    route.fulfill({ json: { methods: ['GOOGLE'] } }),
  );
  await page.goto('/prihlaseni');
  await expect(page.getByText('Doma neukládá vaše heslo')).toBeVisible();
  await expect(page.getByText('Máte pozvánku do domácnosti?')).toBeVisible();
});

test('a failed Google sign-in is explained', async ({ page }) => {
  await page.goto('/prihlaseni?chyba=google');
  await expect(page.getByRole('alert')).toContainText('Google');
});

test('a new Google user creates a household', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('link', { name: 'Pokračovat přes Google' }).click();
  await expect(page).toHaveURL(/\/zalozeni-domacnosti$/);

  await page.getByRole('button', { name: 'Založit domácnost' }).click();
  await expect(page.getByText('Vyplňte název domácnosti.')).toBeVisible();

  await page.getByLabel('Název domácnosti').fill('Svobodovi');
  await page.getByLabel('Vaše jméno').fill('Jan Svoboda');
  await page.getByRole('button', { name: 'Založit domácnost' }).click();
  await expect(page).toHaveURL(/\/stravovani\/recepty$/);

  await page.getByRole('link', { name: 'Domácnost' }).click();
  await expect(page.getByRole('heading', { name: 'Svobodovi' })).toBeVisible();
  await expect(page.getByText('1 člen domácnosti')).toBeVisible();
});

test('an invited user joins the household', async ({ page }) => {
  await signIn(page, 'pozvany');
  await expect(page.getByRole('heading', { name: /Novákovi vás přidala/ })).toBeVisible();
  await page.goto('/domacnost');
  await expect(page).toHaveURL(/\/pozvanka$/);

  await page.getByRole('button', { name: 'Připojit se' }).click();
  await expect(page).toHaveURL(/\/stravovani\/recepty$/);
  await page.getByRole('link', { name: 'Domácnost' }).click();
  await expect(page.getByRole('listitem').filter({ hasText: 'Jana' })).toContainText('(vy)');
});

test('an invited user declines and may create a household', async ({ page }) => {
  await signIn(page, 'pozvany');
  await page.getByRole('button', { name: 'Odmítnout' }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Odmítnout' }).click();
  await expect(page).toHaveURL(/\/zalozeni-domacnosti$/);
});

test('an invited user may skip the invitation', async ({ page }) => {
  await signIn(page, 'pozvany');
  await page.getByRole('link', { name: 'Založit vlastní domácnost' }).click();
  await expect(page).toHaveURL(/\/zalozeni-domacnosti$/);
});
