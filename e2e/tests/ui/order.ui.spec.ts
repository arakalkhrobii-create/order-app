import { test, expect } from '@playwright/test';

// Student: 202310877
const STUDENT_ID = '202310877';

test.describe(`Order form [${STUDENT_ID}]`, () => {
  test('valid order shows a confirmation containing PAID', async ({ page }) => {
    await page.goto('/');

    await page.getByLabel('Customer ID').fill(`C-${STUDENT_ID}`);
    await page.getByLabel('Quantity').fill('2');
    await page.getByLabel('Unit price').fill('30');
    await page.getByRole('button', { name: 'Place order' }).click();

    await expect(page.getByText(/PAID/)).toBeVisible();
  });

  test('invalid quantity shows an error message', async ({ page }) => {
    await page.goto('/');

    await page.getByLabel('Customer ID').fill('C-1');
    await page.getByLabel('Quantity').fill('0');
    await page.getByLabel('Unit price').fill('30');
    await page.getByRole('button', { name: 'Place order' }).click();

    await expect(page.getByText(/Request rejected/)).toBeVisible();
    await expect(page.getByText(/Quantity must be positive/)).toBeVisible();
  });
});
