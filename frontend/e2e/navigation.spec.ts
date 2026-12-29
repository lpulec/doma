import { expect, test } from '@playwright/test';

const viewports = [
  { name: 'mobil', size: { width: 390, height: 844 } },
  { name: 'desktop', size: { width: 1280, height: 800 } },
];

for (const { name, size } of viewports) {
  test(`navigation highlights Vaření (${name})`, async ({ page }) => {
    await page.setViewportSize(size);
    await page.goto('/');

    await expect(page).toHaveURL(/\/vareni$/);
    const link = page.getByRole('navigation').getByRole('link', { name: 'Vaření' });
    await expect(link).toHaveAttribute('aria-current', 'page');

    const nav = await page.getByRole('navigation').boundingBox();
    if (!nav) {
      throw new Error('Navigation has no bounding box');
    }
    if (name === 'mobil') {
      expect(nav.y + nav.height).toBeGreaterThanOrEqual(size.height - 1);
      expect(nav.width).toBeGreaterThanOrEqual(size.width - 1);
    } else {
      expect(nav.x).toBe(0);
      expect(nav.height).toBeGreaterThanOrEqual(size.height - 1);
    }

    const box = await link.boundingBox();
    if (!box) {
      throw new Error('Link has no bounding box');
    }
    expect(box.width).toBeGreaterThanOrEqual(44);
    expect(box.height).toBeGreaterThanOrEqual(44);
  });
}
