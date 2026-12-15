import { test, expect, Page } from '@playwright/test';

// MCBH-24 CUST-02: visitors see the team, customers pick a barber for a service.
const haircut = '11111111-1111-4111-8111-111111111111';
const sam = {
  barberId: 'barber-sam',
  firstName: 'Sam',
  lastName: 'Fade',
  bio: 'Skin fades and beard trims.',
  profilePhotoUrl: null,
  serviceIds: [haircut],
};
const lea = {
  barberId: 'barber-lea',
  firstName: 'Léa',
  lastName: 'Curl',
  bio: null,
  profilePhotoUrl: null,
  serviceIds: [haircut],
};

/** Answers GET /api/v1/barbers/active (with or without ?serviceId=) and remembers the URLs asked for. */
async function mockActiveBarbers(page: Page, barbers: object[], status = 200): Promise<URL[]> {
  const calls: URL[] = [];
  // The trailing * matters: without it the pattern does not match a URL that has a query string.
  await page.route('**/api/v1/barbers/active*', (route) => {
    calls.push(new URL(route.request().url()));
    return status === 200 ? route.fulfill({ json: barbers }) : route.fulfill({ status, json: {} });
  });
  return calls;
}

test('a visitor who is not logged in can see the barbers', async ({ page }) => {
  const calls = await mockActiveBarbers(page, [sam, lea]);

  await page.goto('/barbers');

  await expect(page.getByRole('heading', { name: 'Our barbers' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Sam Fade' })).toBeVisible();
  await expect(page.getByText('Skin fades and beard trims.')).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Léa Curl' })).toBeVisible();
  await expect(page.getByText('LC', { exact: true })).toBeVisible(); // initials when there is no photo
  await expect(page.getByRole('link', { name: 'Book an appointment' })).toHaveAttribute(
    'href',
    '/services',
  ); // booking starts by choosing a service
  expect(calls[0].searchParams.has('serviceId')).toBe(false); // the public list is not filtered
});

test('a customer picks a barber for the chosen service', async ({ page }) => {
  const calls = await mockActiveBarbers(page, [sam, lea]);

  await page.goto(`/book?serviceId=${haircut}&testRole=CUSTOMER`);

  const continueButton = page.getByRole('button', { name: 'Continue' });
  await expect(page.getByRole('radio')).toHaveCount(3);
  expect(calls[0].searchParams.get('serviceId')).toBe(haircut);
  await expect(continueButton).toBeDisabled();

  await page.getByRole('radio', { name: /Sam Fade/ }).check();
  await continueButton.click();

  await expect(page).toHaveURL(/barberId=barber-sam/);
  await expect(page).toHaveURL(new RegExp(`serviceId=${haircut}`));
});

test('a customer can choose No preference with the keyboard', async ({ page }) => {
  await mockActiveBarbers(page, [sam]);
  await page.goto(`/book?serviceId=${haircut}&testRole=CUSTOMER`);

  const noPreference = page.getByRole('radio', { name: /No preference/ });
  await noPreference.focus();
  await page.keyboard.press('Space');
  await expect(noPreference).toBeChecked();
  await page.keyboard.press('ArrowDown'); // arrow keys move inside the radio group
  await expect(page.getByRole('radio', { name: /Sam Fade/ })).toBeChecked();
  await page.keyboard.press('ArrowUp');
  await page.getByRole('button', { name: 'Continue' }).click();

  await expect(page).toHaveURL(/barberId=any/);
});

test('booking without a service asks the customer to choose one first', async ({ page }) => {
  const calls = await mockActiveBarbers(page, [sam]);
  await page.goto('/book?testRole=CUSTOMER');

  await expect(page.getByText('Choose a service first')).toBeVisible();
  await expect(page.getByRole('link', { name: 'See services' })).toHaveAttribute(
    'href',
    '/services',
  );
  expect(calls).toHaveLength(0); // no request without a service
});

test('the customer sees a message when no barber offers the service', async ({ page }) => {
  await mockActiveBarbers(page, []);
  await page.goto(`/book?serviceId=${haircut}&testRole=CUSTOMER`);

  await expect(page.getByText('No barber offers this service right now.')).toBeVisible();
  await expect(page.getByRole('radio', { name: /No preference/ })).toBeVisible();
});

test('the barbers page shows an error when the server fails', async ({ page }) => {
  await mockActiveBarbers(page, [], 500);
  await page.goto('/barbers');

  await expect(page.getByRole('alert')).toHaveText(
    "We couldn't load the barbers. Please try again.",
  );
});
