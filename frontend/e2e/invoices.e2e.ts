import { test, expect, Page } from '@playwright/test';

test.use({ timezoneId: 'America/Toronto' });

const alex = {
  invoiceId: 'invoice-1',
  invoiceNumber: 'INV-1049',
  customerName: 'Alex Martin',
  customerEmail: 'alex@example.com',
  appointmentDate: '2027-01-05',
  startTime: '10:30:00',
  serviceName: 'Haircut',
  barberName: 'Sam Fade',
  total: 40.24,
  emailStatus: 'FAILED',
};
const lea = {
  ...alex,
  invoiceId: 'invoice-2',
  invoiceNumber: 'INV-1048',
  customerName: 'Léa Roy',
  customerEmail: 'lea@example.com',
  emailStatus: 'SENT',
};

async function open(page: Page, resendStatus = 200) {
  const emails: string[] = [];
  await page.route(/\/api\/v1\/invoices(\?.*)?$/, (route) => {
    const params = new URL(route.request().url()).searchParams;
    const search = (params.get('search') ?? '').toLowerCase();
    const invoices = [alex, lea].filter((invoice) =>
      `${invoice.customerName} ${invoice.invoiceNumber}`.toLowerCase().includes(search),
    );
    return route.fulfill({ json: { invoices, more: false } });
  });
  await page.route('**/api/v1/invoices/*/resend', (route) => {
    const { email } = route.request().postDataJSON() as { email: string };
    emails.push(email);
    return resendStatus === 200
      ? route.fulfill({ json: { ...alex, customerEmail: email, emailStatus: 'SENT' } })
      : route.fulfill({ status: resendStatus, json: {} });
  });
  await page.goto('/admin/invoices?testRole=ADMIN');
  return emails;
}

const row = (page: Page, number: string) => page.getByRole('row').filter({ hasText: number });

test('admin finds an invoice and resends it in one click', async ({ page }) => {
  const emails = await open(page);
  await page.getByLabel('Customer name or invoice number').fill('alex');
  await page.getByRole('button', { name: 'Search' }).click();
  await expect(row(page, 'INV-1048')).toHaveCount(0);

  const resend = page.getByRole('button', { name: 'Resend INV-1049', exact: true });
  await resend.focus();
  await page.keyboard.press('Enter');

  await expect(page.getByRole('status')).toHaveText('INV-1049 was sent to alex@example.com.');
  await expect(row(page, 'INV-1049').locator('.badge')).toHaveText('Sent');
  await expect(resend).toBeFocused();
  expect(emails).toEqual(['alex@example.com']);
});

test('admin sends an invoice to another address', async ({ page }) => {
  const emails = await open(page);
  const change = page.getByRole('button', { name: 'Change the email and resend INV-1049' });
  await change.click();
  const email = page.getByRole('dialog').getByLabel('Email address');
  await expect(email).toBeFocused();
  await expect(email).toHaveValue('alex@example.com');

  await page.keyboard.press('Escape');
  await expect(page.getByRole('dialog')).toHaveCount(0);
  await expect(change).toBeFocused();

  await change.click();
  await email.fill('new@example.com');
  await page.keyboard.press('Enter');
  await expect(row(page, 'INV-1049')).toContainText('was sent to new@example.com');
  await expect(change).toBeFocused();
  expect(emails).toEqual(['new@example.com']);
});

test('a failed resend is explained in French', async ({ page }) => {
  await page.addInitScript(() => localStorage.setItem('mcbh.language', 'fr'));
  await open(page, 502);
  await page.getByRole('button', { name: 'Renvoyer INV-1049', exact: true }).click();
  await expect(row(page, 'INV-1049')).toContainText("La facture n'a pas pu être envoyée.");
});

test('a customer cannot open the invoices page', async ({ page }) => {
  await page.goto('/admin/invoices?testRole=CUSTOMER');
  await expect(page.getByRole('heading', { name: 'Invoices' })).toHaveCount(0);
});
