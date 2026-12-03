import { expect, test } from '@playwright/test';
import { randomUUID } from 'node:crypto';

function dateFromToday(days) {
  const date = new Date();
  date.setDate(date.getDate() + days);
  return [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'),
    String(date.getDate()).padStart(2, '0')].join('-');
}

test('public catalog and customer route protection on mobile', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto('/bookings');
  await expect(page).toHaveURL(/\/login$/);
  await page.goto('/');
  await page.getByRole('textbox', { name: 'Hotel name or city' }).fill('Mumbai');
  await page.getByRole('button', { name: 'Search' }).click();
  await expect(page.getByRole('link', { name: 'The Grand Palace Hotel' })).toBeVisible();
  await expect.poll(async () => page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(390);
});

test('customer can book, simulate payment and cancel from the browser', async ({ page }) => {
  const email = 'browser-' + randomUUID().slice(0, 8) + '@example.com';
  const password = 'Test1!' + randomUUID();
  const csrf = await (await page.request.get('/api/auth/csrf')).json();
  const registration = await page.request.post('/api/auth/register', {
    headers: { [csrf.headerName]: csrf.token },
    data: { email, password, fullName: 'Browser Test' },
  });
  expect(registration.ok()).toBeTruthy();
  await page.goto('/admin');
  await expect(page).toHaveURL(/\/$/);
  await page.getByRole('link', { name: 'The Grand Palace Hotel' }).click();
  await page.getByTestId('room-details').first().click();
  await page.getByRole('button', { name: 'Check availability' }).click();
  expect(await page.getByLabel('Check-in').evaluate((input) => input.validity.valueMissing)).toBe(true);
  await page.getByLabel('Check-in').fill(dateFromToday(18));
  await page.getByLabel('Check-out').fill(dateFromToday(20));
  await page.getByRole('button', { name: 'Check availability' }).click();
  await expect(page.getByRole('status')).toHaveText('Available for these dates.');
  await page.getByRole('button', { name: 'Reserve room' }).click();
  await expect(page.getByRole('heading', { name: 'Simulated payment' })).toBeVisible();
  await page.getByLabel('Test result').selectOption('DECLINED');
  await page.getByRole('button', { name: 'Simulate payment' }).click();
  await expect(page.getByText('Simulated payment declined. You can retry.')).toBeVisible();
  await page.getByLabel('Test result').selectOption('APPROVED');
  await page.getByRole('button', { name: 'Simulate payment' }).click();
  await expect(page.getByText(/· CONFIRMED/)).toBeVisible();
  await page.getByRole('button', { name: 'Cancel booking' }).click();
  await expect(page.getByText(/· CANCELLED/)).toBeVisible();
});