# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: rag-flow.spec.js >> RAG Pipeline Flow >> should upload a document, wait for processing, and get a grounded answer
- Location: tests/rag-flow.spec.js:10:3

# Error details

```
Test timeout of 120000ms exceeded while running "beforeEach" hook.
```

```
Error: page.fill: Test timeout of 120000ms exceeded.
Call log:
  - waiting for locator('input[placeholder="Email address"]')
    - waiting for" http://localhost:5175/login" navigation to finish...
    - navigated to "http://localhost:5175/login"

```

# Test source

```ts
  1  | import { expect } from '@playwright/test';
  2  | 
  3  | export async function login(page, email, password) {
  4  |   await page.goto('/login');
> 5  |   await page.fill('input[placeholder="Email address"]', email);
     |              ^ Error: page.fill: Test timeout of 120000ms exceeded.
  6  |   await page.fill('input[placeholder="Password"]', password);
  7  |   await page.click('button:has-text("Sign in")');
  8  |   await expect(page).toHaveURL('/dashboard');
  9  | }
  10 | 
  11 | export async function uploadDocument(page, filePath) {
  12 |   // Use file input ref click approach if hidden
  13 |   const [fileChooser] = await Promise.all([
  14 |     page.waitForEvent('filechooser'),
  15 |     page.click('button:has(.lucide-upload)') // Select by icon icon color/path is tricky, use button near text
  16 |   ]);
  17 |   await fileChooser.setFiles(filePath);
  18 | }
  19 | 
  20 | export async function waitForProcessing(page, filename) {
  21 |   await page.waitForFunction(
  22 |     (fname) => {
  23 |       const docs = Array.from(document.querySelectorAll('.p-3.bg-gray-50'));
  24 |       const target = docs.find(d => d.innerText.includes(fname));
  25 |       return target && target.innerText.includes('PROCESSED');
  26 |     },
  27 |     filename,
  28 |     { timeout: 60000, polling: 5000 }
  29 |   );
  30 | }
  31 | 
  32 | export async function askQuestion(page, question) {
  33 |   await page.fill('input[placeholder*="How can I help"]', question);
  34 |   await page.click('button:has(.lucide-send)');
  35 | }
  36 | 
```