import { expect, test } from '@playwright/test';

test('administrator signs in and loads every management screen', async ({ page }) => {
  const email = process.env.HOTELEASE_TEST_ADMIN_EMAIL;
  const password = process.env.HOTELEASE_TEST_ADMIN_PASSWORD;
  test.skip(!email || !password, 'Provide credentials for a disposable demo administrator.');

  await page.goto('/admin');
  await expect(page).toHaveURL(/\/admin\/login$/);
  await page.getByPlaceholder('Enter your email').fill(email);
  await page.getByPlaceholder('Enter your password').fill(password);
  await page.locator('button[type="submit"]').click();
  await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible();

  const screens = [
    ['hotels', 'Hotel Management', '/api/admin/hotels'],
    ['rooms', 'Room Management', '/api/admin/hotels'],
    ['bookings', 'Booking Management', '/api/admin/bookings'],
    ['customers', 'Customer Management', '/api/admin/customers'],
    ['reviews', 'Review Management', '/api/admin/reviews'],
    ['reports', 'Dashboard', '/api/admin/dashboard'],
  ];
  for (const [route, title, endpoint] of screens) {
    const data = page.waitForResponse((response) =>
      new URL(response.url()).pathname === endpoint && response.request().method() === 'GET');
    await page.goto('/admin/' + route);
    await expect(page.getByRole('heading', { name: title })).toBeVisible();
    expect((await data).status()).toBe(200);
    if (route === 'rooms') {
      await page.getByLabel('Hotel', { exact: true }).selectOption({ label: 'The Grand Palace Hotel' });
      await expect(page.getByRole('cell', { name: 'Ocean View Deluxe' })).toBeVisible();
    }
  }
});