import { expect, test } from '@playwright/test';
import { DESKTOP, PHONE, signIn, TABLET } from './app';

for (const size of [PHONE, TABLET, DESKTOP]) {
  test(`navigation at ${size.width} px`, async ({ page }) => {
    await page.setViewportSize(size);
    await signIn(page, 'spravce');

    await expect(page).toHaveURL(/\/stravovani\/recepty$/);
    await expect(page).toHaveTitle('Stravování');
    await expect(page.getByRole('heading', { name: 'Stravování' })).toBeVisible();
    await expect(page.getByRole('tab', { name: 'Recepty' })).toHaveAttribute(
      'aria-selected',
      'true',
    );
    await expect(page.getByText('Vaření')).toHaveCount(0);

    const navigation = page.getByRole('navigation', { name: 'Hlavní navigace' });
    const link = navigation.getByRole('link', { name: 'Stravování' });
    await expect(link).toHaveAttribute('aria-current', 'page');

    const bar = await navigation.boundingBox();
    const target = await link.boundingBox();
    if (!bar || !target) {
      throw new Error('Navigation is not visible');
    }
    if (size === PHONE) {
      expect(bar.y).toBeGreaterThan(size.height / 2);
      expect(bar.y + bar.height).toBeLessThanOrEqual(size.height);
    } else {
      expect(bar.x + bar.width).toBeLessThanOrEqual(size === TABLET ? 88 : 248);
    }
    expect(target.width).toBeGreaterThanOrEqual(44);
    expect(target.height).toBeGreaterThanOrEqual(44);
    await expect(navigation.getByRole('link')).toHaveText([
      /Stravování$/,
      /Nákupní seznamy$/,
      /Domácnost$/,
    ]);

    // Nothing may overflow sideways.
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow).toBe(0);
  });
}
