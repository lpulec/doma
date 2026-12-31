import { expect, Page } from '@playwright/test';

export const PHONE = { width: 390, height: 844 };
export const TABLET = { width: 1024, height: 768 };
export const DESKTOP = { width: 1280, height: 800 };

/** Accounts of the mock server, see mock/data.ts. */
export async function signIn(page: Page, account: string, password = 'doma'): Promise<void> {
  await page.goto('/prihlaseni');
  await page.getByLabel('E-mail').fill(`${account}@example.com`);
  await page.getByLabel('Heslo', { exact: true }).fill(password);
  await page.getByRole('button', { name: 'Přihlásit se' }).click();
}

export async function openHousehold(page: Page, account: string): Promise<void> {
  await signIn(page, account);
  await expect(page.getByRole('heading', { name: 'Stravování' })).toBeVisible();
  await page.getByRole('link', { name: 'Domácnost' }).click();
  await expect(page.getByRole('heading', { name: 'Novákovi' })).toBeVisible();
}
