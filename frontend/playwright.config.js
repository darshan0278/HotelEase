import { defineConfig } from '@playwright/test';

export default defineConfig({
  testDir: './tests',
  use: {
    baseURL: process.env.HOTELEASE_TEST_URL || 'http://127.0.0.1:5173',
    channel: process.env.HOTELEASE_TEST_BROWSER || 'chromium',
  },
});