import { test, expect } from '@playwright/test';
import { login } from './helpers';

test.describe('Authentication', () => {
  test('should login successfully with valid credentials', async ({ page }) => {
    // Note: This requires a pre-created user in the test DB
    // In BaseIntegrationTest we usually have admin@tenanta.com / Password123!
    await login(page, 'admin@tenanta.com', 'Password123!');
    
    // Check local storage
    const token = await page.evaluate(() => localStorage.getItem('token'));
    const tenantId = await page.evaluate(() => localStorage.getItem('tenantId'));
    
    expect(token).toBeTruthy();
    expect(tenantId).toBeTruthy();
    await expect(page).toHaveURL('/dashboard');
  });

  test('should show error for invalid credentials', async ({ page }) => {
    await page.goto('/login');
    await page.fill('input[placeholder="Email address"]', 'wrong@casemind.ai');
    await page.fill('input[placeholder="Password"]', 'wrongpass');
    await page.click('button:has-text("Sign in")');
    
    await expect(page.locator('text=Invalid email or password')).toBeVisible();
  });
});
