import { test, expect, Page } from '@playwright/test';

// MCBH-25 CUST-03: the booking flow from the services page up to (not including) the confirmation.
// The clock is fixed on Monday 2027-01-04 at 08:00 in the shop's time zone, so dates are predictable.
test.use({ timezoneId: 'America/Toronto' });

const MONDAY = '2027-01-04';
const TUESDAY = '2027-01-05';
const haircut = 'haircut';

const services = [
  {
    serviceId: haircut,
    name: 'Haircut',
    description: 'Clipper or scissors, wash included',
    category: 'HAIRCUT',
    durationMinutes: 30,
    price: 35,
    active: true,
    badge: null,
    priceFrom: false,
  },
];
const barber = (barberId: string, firstName: string, lastName: string) => ({
  barberId,
  firstName,
  lastName,
  bio: null,
  profilePhotoUrl: null,
  serviceIds: [haircut],
});
const sam = barber('barber-sam', 'Sam', 'Fade');
const lea = barber('barber-lea', 'Léa', 'Curl');

const slot = (b: typeof sam, startTime: string, endTime: string) => ({
  barberId: b.barberId,
  barberName: `${b.firstName} ${b.lastName}`,
  startTime,
  endTime,
});
// Monday is fully booked; on Tuesday Sam and Léa both have free times.
const tuesdaySlots = [
  slot(sam, '10:00', '10:30'),
  slot(lea, '10:30', '11:00'),
  slot(sam, '10:30', '11:00'),
  slot(lea, '11:00', '11:30'),
];

/** Mocks the APIs of the flow and returns the slot requests the page made. */
async function mockBookingApis(page: Page, slotsStatus = 200): Promise<URL[]> {
  const slotCalls: URL[] = [];
  await page.clock.setFixedTime(new Date('2027-01-04T08:00:00-05:00'));
  await page.route('**/api/v1/services', (route) => route.fulfill({ json: services }));
  await page.route('**/api/v1/invoices/tax-rates', (route) => route.fulfill({ status: 204 }));
  await page.route('**/api/v1/barbers/active*', (route) => route.fulfill({ json: [sam, lea] }));
  await page.route('**/api/v1/appointments/slots*', (route) => {
    const url = new URL(route.request().url());
    slotCalls.push(url);
    if (slotsStatus !== 200) {
      return route.fulfill({ status: slotsStatus, json: { message: 'Down', fieldErrors: {} } });
    }
    const date = url.searchParams.get('date');
    const barberId = url.searchParams.get('barberId');
    const slots =
      date === TUESDAY ? tuesdaySlots.filter((s) => !barberId || s.barberId === barberId) : [];
    return route.fulfill({
      json: { date, serviceId: haircut, serviceName: 'Haircut', durationMinutes: 30, slots },
    });
  });
  return slotCalls;
}

test('a customer goes from a service to a barber and a free time, ready to confirm', async ({
  page,
}) => {
  test.slow(); // first test against a cold ng serve
  const slotCalls = await mockBookingApis(page);

  // Step 1: the service
  await page.goto('/services?testRole=CUSTOMER');
  await page.getByRole('link', { name: 'Book Haircut' }).click();
  await expect(page).toHaveURL(/\/book\?serviceId=haircut$/);

  // Step 2: the barber
  await page.getByRole('radio', { name: /Sam Fade/ }).check();
  await page.getByRole('button', { name: 'Continue' }).click();

  // Step 3: today has no free time, so the customer moves to the next day
  await expect(page.getByText('Choose a date and time')).toBeVisible();
  await expect(page.getByText('Barber: Sam Fade')).toBeVisible();
  await expect(page.getByLabel('Date')).toHaveValue(MONDAY);
  await expect(page.getByText('No free times on Monday, January 4, 2027')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Previous day' })).toBeDisabled();

  await page.getByRole('button', { name: 'Next day' }).first().click();
  await expect(page.getByText('Free times on Tuesday, January 5, 2027')).toBeVisible();
  await expect(page.getByLabel('Date')).toHaveValue(TUESDAY);
  await expect(page.getByRole('radio')).toHaveCount(2); // only Sam's times
  await expect(page.getByRole('button', { name: 'Continue' })).toBeDisabled();

  await page.getByRole('radio', { name: /^10:30\sa\.m\. with Sam Fade$/ }).check();
  await expect(page.getByRole('status')).toHaveText(
    /Haircut with Sam Fade on Tuesday, January 5, 2027 at 10:30\sa\.m\. \(30 min\)/,
  );

  // Continue hands the choice to the confirmation step (CUST-04) through the URL.
  await page.getByRole('button', { name: 'Continue' }).click();
  await expect(page).toHaveURL(/barberId=barber-sam/);
  await expect(page).toHaveURL(new RegExp(`date=${TUESDAY}&time=10:30&slotBarberId=barber-sam`));

  expect(slotCalls.map((u) => u.searchParams.get('date'))).toEqual([MONDAY, TUESDAY]);
  expect(slotCalls[0].searchParams.get('serviceId')).toBe(haircut);
  expect(slotCalls[0].searchParams.get('barberId')).toBe('barber-sam');
});

test('No preference shows every barber’s free times under their name', async ({ page }) => {
  const slotCalls = await mockBookingApis(page);

  await page.goto(`/book?serviceId=${haircut}&testRole=CUSTOMER`);
  await page.getByRole('radio', { name: /No preference/ }).check();
  await page.getByRole('button', { name: 'Continue' }).click();
  await expect(page.getByText('Barber: No preference')).toBeVisible();

  await page.getByLabel('Date').fill(TUESDAY);
  await page.getByLabel('Date').dispatchEvent('change');

  await expect(page.getByRole('heading', { name: 'Léa Curl' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Sam Fade' })).toBeVisible();
  await expect(page.getByRole('radio')).toHaveCount(4);

  await page.getByRole('radio', { name: /^11:00\sa\.m\. with Léa Curl$/ }).check();
  await expect(page.getByRole('status')).toContainText('with Léa Curl');
  await page.getByRole('button', { name: 'Continue' }).click();

  await expect(page).toHaveURL(/barberId=any/);
  await expect(page).toHaveURL(/time=11:00&slotBarberId=barber-lea/);
  expect(slotCalls.at(-1)!.searchParams.has('barberId')).toBe(false);
});

test('Change barber goes back to step 2 with the barber still selected', async ({ page }) => {
  await mockBookingApis(page);
  await page.goto(
    `/book?serviceId=${haircut}&barberId=barber-sam&date=${TUESDAY}&testRole=CUSTOMER`,
  );
  await expect(page.getByRole('radio')).toHaveCount(2);

  await page.getByRole('button', { name: 'Change barber' }).click();

  await expect(page.getByRole('group', { name: 'Choose your barber' })).toBeVisible();
  await expect(page.getByRole('radio', { name: /Sam Fade/ })).toBeChecked();
  await expect(page).not.toHaveURL(/date=/);
});

test('the time step is in French', async ({ page }) => {
  await page.addInitScript(() => localStorage.setItem('mcbh.language', 'fr'));
  await mockBookingApis(page);

  await page.goto(`/book?serviceId=${haircut}&barberId=barber-sam&testRole=CUSTOMER`);

  await expect(page.getByText('Choisissez une date et une heure')).toBeVisible();
  await expect(page.getByText('Aucune heure libre le lundi 4 janvier 2027')).toBeVisible();
  await page.getByRole('button', { name: 'Jour suivant' }).first().click();
  await expect(page.getByText('Heures libres le mardi 5 janvier 2027')).toBeVisible();
  await page
    .getByRole('radio', { name: /avec Sam Fade$/ })
    .first()
    .check();
  await expect(page.getByRole('status')).toContainText(
    'Haircut avec Sam Fade le mardi 5 janvier 2027',
  );
});

test('the customer can try again when the free times cannot be loaded', async ({ page }) => {
  const slotCalls = await mockBookingApis(page, 503);
  await page.goto(`/book?serviceId=${haircut}&barberId=barber-sam&testRole=CUSTOMER`);

  await expect(page.getByRole('alert')).toHaveText(
    "We couldn't load the free times. Please try again.",
  );
  await page.getByRole('button', { name: 'Try again' }).click();
  await expect.poll(() => slotCalls.length).toBe(2);
});
