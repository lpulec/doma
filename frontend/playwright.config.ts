import { defineConfig } from '@playwright/test';

export default defineConfig({
  testDir: 'e2e',
  fullyParallel: true,
  reporter: 'list',
  use: { baseURL: 'http://localhost:4300', locale: 'cs-CZ' },
  webServer: {
    command: 'npm run start:mock',
    url: 'http://localhost:4300',
    reuseExistingServer: true,
  },
});
