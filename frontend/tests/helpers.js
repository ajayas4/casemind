import { expect } from '@playwright/test';

export async function login(page, email, password) {
  await page.goto('/login');
  await page.fill('input[placeholder="Email address"]', email);
  await page.fill('input[placeholder="Password"]', password);
  await page.click('button:has-text("Sign in")');
  await expect(page).toHaveURL('/dashboard');
}

export async function uploadDocument(page, filePath) {
  // Use file input ref click approach if hidden
  const [fileChooser] = await Promise.all([
    page.waitForEvent('filechooser'),
    page.click('button:has(.lucide-upload)') // Select by icon icon color/path is tricky, use button near text
  ]);
  await fileChooser.setFiles(filePath);
}

export async function waitForProcessing(page, filename) {
  await page.waitForFunction(
    (fname) => {
      const docs = Array.from(document.querySelectorAll('.p-3.bg-gray-50'));
      const target = docs.find(d => d.innerText.includes(fname));
      return target && target.innerText.includes('PROCESSED');
    },
    filename,
    { timeout: 60000, polling: 5000 }
  );
}

export async function askQuestion(page, question) {
  await page.fill('input[placeholder*="How can I help"]', question);
  await page.click('button:has(.lucide-send)');
}
