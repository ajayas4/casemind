import { test, expect } from '@playwright/test';
import { login, uploadDocument, waitForProcessing, askQuestion } from './helpers';
import path from 'path';

test.describe('RAG Pipeline Flow', () => {
  test.beforeEach(async ({ page }) => {
    await login(page, 'admin@tenanta.com', 'password');
  });

  test('should upload a document, wait for processing, and get a grounded answer', async ({ page }) => {
    const caseId = 'Law Firm A';
    await page.click(`text=${caseId}`);
    await expect(page).toHaveURL(new RegExp(`/case/${caseId}`));

    const filePath = path.resolve(__dirname, 'data/sample-contract.pdf');
    await uploadDocument(page, filePath);

    // Verify it appears in side bar
    await expect(page.locator('text=sample-contract.pdf')).toBeVisible();
    
    // Wait for async processing
    console.log("Waiting for document to be PROCESSED...");
    await waitForProcessing(page, 'sample-contract.pdf');
    console.log("Document processed!");

    // Ask a question
    await askQuestion(page, 'What is the limit for late payment penalty?');

    // Verify response
    await expect(page.locator('.bg-white.border.text-gray-800')).toBeVisible({ timeout: 20000 });
    const botResponse = page.locator('.bg-white.border.text-gray-800').last();
    await expect(botResponse).toContainText('penalty');
    
    // Verify sources
    await expect(botResponse.locator('text=Sources')).toBeVisible();
    await expect(botResponse.locator('text=sample-contract.pdf')).toBeVisible();

    // Capture final proof
    await page.screenshot({ path: 'tests/data/rag-demo-success.png', fullPage: true });
  });
});
