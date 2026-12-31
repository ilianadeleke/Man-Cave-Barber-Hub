import { test, expect, Page } from '@playwright/test';

// CUST-04a: the whole booking on one page at /customer/book, then the confirmation page once it is saved.
// The clock is fixed on Monday 2027-01-04 at 08:00 in the shop's time zone, so the week is predictable.
test.use({ timezoneId: 'America/Toronto' });

const MONDAY = '2027-01-04';
const TUESDAY = '2027-01-05';
const NEXT_MONDAY = '2027-01-11';

const service = (serviceId: string, name: string, durationMinutes: number, price: number) => ({
  serviceId,
  name,
  description: `${name} description`,
  category: 'HAIRCUT',
  durationMinutes,
  price,
  active: true,
  badge: null,
  priceFrom: false,
});
const haircut = service('haircut', 'Haircut', 30, 35);
const beard = service('beard', 'Beard trim', 30, 25);

const barber = (barberId: string, firstName: string, lastName: string, serviceIds: string[]) => ({
  barberId,
  firstName,
  lastName,
  bio: null,
  profilePhotoUrl: null,
  serviceIds,
});
const sam = barber('barber-sam', 'Sam', 'Fade', ['haircut', 'beard']);
const lea = barber('barber-lea', 'Léa', 'Curl', ['haircut']);

type Barber = typeof sam;
const slot = (b: Barber, startTime: string, endTime: string) => ({
  barberId: b.barberId,
  barberName: `${b.firstName} ${b.lastName}`,
  startTime,
  endTime,
});
const hours = (b: Barber, startTime: string, endTime: string) => ({
  barberId: b.barberId,
  startTime,
  endTime,
});
const day = (date: string, workingHours: object[] = [], slots: object[] = []) => ({
  date,
  workingHours,
  slots,
});

// Monday: both work but everything is booked (Full). Tuesday: Sam 10-12 (10:30 booked), Léa 13-15.
// The rest of the week nobody works (Off). Next week: Sam on Monday at 10:00.
function week(serviceId: string, from: string) {
  const dates = Array.from({ length: 7 }, (_, i) => {
    const d = new Date(`${from}T00:00:00Z`);
    d.setUTCDate(d.getUTCDate() + i);
    return d.toISOString().slice(0, 10);
  });
  const offered = serviceId === 'beard' ? [sam] : [sam, lea];
  const days = dates.map((date) => {
    if (date === MONDAY) {
      return day(
        date,
        offered.map((b) => hours(b, '10:00', '12:00')),
      );
    }
    if (date === TUESDAY) {
      const working = [hours(sam, '10:00', '12:00')];
      const slots = [
        slot(sam, '10:00', '10:30'),
        slot(sam, '11:00', '11:30'),
        slot(sam, '11:30', '12:00'),
      ];
      if (offered.includes(lea)) {
        working.push(hours(lea, '13:00', '15:00'));
        slots.push(slot(lea, '13:00', '13:30'), slot(lea, '14:00', '14:30'));
      }
      return day(date, working, slots);
    }
    if (date === NEXT_MONDAY) {
      return day(date, [hours(sam, '10:00', '11:00')], [slot(sam, '10:00', '10:30')]);
    }
    return day(date);
  });
  const chosen = serviceId === 'beard' ? beard : haircut;
  return {
    serviceId,
    serviceName: chosen.name,
    durationMinutes: 30,
    price: chosen.price,
    stepMinutes: 30,
    days,
  };
}

interface Calls {
  weeks: URL[];
  bookings: Record<string, string>[];
}

/** Mocks every API of the booking and confirmation pages. With `failFirstConfirm`, the first Confirm fails. */
async function mockBookingApis(page: Page, failFirstConfirm = false): Promise<Calls> {
  const calls: Calls = { weeks: [], bookings: [] };
  const saved = new Map<string, object>();
  await page.clock.setFixedTime(new Date('2027-01-04T08:00:00-05:00'));
  await page.route('**/api/v1/services', (route) => route.fulfill({ json: [haircut, beard] }));
  await page.route('**/api/v1/invoices/shop-info', (route) =>
    route.fulfill({
      json: {
        businessName: 'Man Cave Barber Studio',
        phone: '+15146042040',
        street: '3678 Ch. de Chambly',
        city: 'Longueuil',
        province: 'QC',
        postalCode: 'J4L 1N8',
      },
    }),
  );
  await page.route('**/api/v1/invoices/tax-rates', (route) =>
    route.fulfill({ json: { gstRate: 5, qstRate: 9.975 } }),
  );
  await page.route('**/api/v1/invoices/appointments/*', (route) =>
    route.fulfill({
      json: { invoiceNumber: 'INV-1049', email: 'alex@example.com', emailStatus: 'SENT' },
    }),
  );
  await page.route('**/api/v1/barbers/active*', (route) => route.fulfill({ json: [sam, lea] }));
  await page.route('**/api/v1/customers/me', (route) =>
    route.fulfill({ json: { firstName: 'Alex', lastName: 'Martin', email: 'alex@example.com' } }),
  );
  await page.route('**/api/v1/appointments/slots/week*', (route) => {
    const url = new URL(route.request().url());
    calls.weeks.push(url);
    return route.fulfill({
      json: week(url.searchParams.get('serviceId') ?? '', url.searchParams.get('from') ?? ''),
    });
  });
  await page.route('**/api/v1/appointments', (route) => {
    const body = route.request().postDataJSON() as Record<string, string>;
    calls.bookings.push(body);
    if (failFirstConfirm && calls.bookings.length === 1) {
      return route.fulfill({ status: 500, json: { message: 'Something went wrong.' } });
    }
    const booked = [sam, lea].find((b) => b.barberId === body['barberId']) ?? sam;
    const chosen = body['serviceId'] === 'beard' ? beard : haircut;
    const appointment = {
      appointmentId: `appointment-${calls.bookings.length}`,
      serviceId: chosen.serviceId,
      serviceName: chosen.name,
      barberId: booked.barberId,
      barberName: `${booked.firstName} ${booked.lastName}`,
      date: body['date'],
      startTime: body['startTime'],
      endTime: '11:30',
      durationMinutes: 30,
      price: chosen.price,
      status: 'BOOKED',
    };
    saved.set(appointment.appointmentId, appointment);
    return route.fulfill({ status: 201, json: appointment });
  });
  // Like the API: only the customer's own appointments exist, anything else is 404.
  await page.route(/\/api\/v1\/appointments\/(?!slots)[^/?]+$/, (route) => {
    const id = new URL(route.request().url()).pathname.split('/').pop() ?? '';
    const appointment = saved.get(id);
    return appointment
      ? route.fulfill({ json: appointment })
      : route.fulfill({ status: 404, json: { message: "We couldn't find this appointment." } });
  });
  return calls;
}

const summary = (page: Page) => page.locator('app-booking-summary');
const time = (page: Page, name: RegExp) => page.getByRole('radio', { name });

test('a customer books a service on one page and confirms it', async ({ page }) => {
  test.slow(); // the first test runs against a cold ng serve
  const calls = await mockBookingApis(page);

  // From the services page: the service is already chosen.
  await page.goto('/services?testRole=CUSTOMER');
  await page.getByRole('link', { name: 'Book Haircut' }).click();
  await expect(page).toHaveURL(/\/customer\/book\?serviceId=haircut/);
  await expect(page.getByRole('heading', { name: 'Book an appointment', level: 1 })).toBeVisible();
  await expect(page.getByRole('navigation', { name: 'Customer menu' })).toBeVisible();
  await expect(page.getByRole('radio', { name: /^Haircut/ })).toBeChecked();
  await expect(summary(page)).toContainText('Haircut');

  // The barber
  await page.getByRole('radio', { name: /Sam Fade/ }).check();

  // The week: Monday is full, Tuesday opens by itself (first day with a free time), Wednesday is off.
  await expect(page.getByText('Week of Jan 4, 2027')).toBeVisible();
  await expect(page.getByRole('radio', { name: /Mon.*4.*Full/ })).toBeDisabled();
  await expect(page.getByRole('radio', { name: /Tue.*5.*Selected/ })).toBeChecked();
  await expect(page.getByRole('radio', { name: /Wed.*6.*Off/ })).toBeDisabled();
  await expect(page.getByRole('button', { name: 'Previous week' })).toBeDisabled();
  await expect(page.getByText(/Next: 10:00\sa\.m\./)).toBeVisible(); // Sam's first free time that day
  await expect(page.getByText(/Next: 1:00\sp\.m\./)).toBeVisible(); // Léa's

  // Times: a booked time is shown, crossed out and not selectable.
  await expect(time(page, /^10:30\sa\.m\., not available$/)).toBeDisabled();
  await time(page, /^11:00\sa\.m\.$/).check();
  await expect(summary(page)).toContainText('Tuesday, January 5, 2027');
  await expect(summary(page)).toContainText(/11:00\sa\.m\./);
  await expect(summary(page)).toContainText('with Sam Fade · 30 min');
  await expect(summary(page)).toContainText('$35.00'); // subtotal
  await expect(summary(page)).toContainText('$1.75'); // GST 5%
  await expect(summary(page)).toContainText('$3.49'); // QST 9.975%
  await expect(summary(page)).toContainText('$40.24'); // estimated total

  // Changing the service keeps the barber, the day and the time (still free for a beard trim).
  await page.getByRole('radio', { name: /^Beard trim/ }).check();
  await expect(page.getByRole('radio', { name: /Sam Fade/ })).toBeChecked();
  await expect(time(page, /^11:00\sa\.m\.$/)).toBeChecked();
  await expect(summary(page)).toContainText('Beard trim');
  await expect(summary(page)).toContainText('$25.00');
  await expect(page).toHaveURL(
    new RegExp(`serviceId=beard&barberId=barber-sam&date=${TUESDAY}&time=11:00`),
  );

  // Nothing is saved before Confirm.
  expect(calls.bookings).toHaveLength(0);
  await page.getByRole('button', { name: 'Confirm booking' }).click();

  // The confirmation page
  await expect(page).toHaveURL(/\/customer\/book\/confirmed\/appointment-1$/);
  expect(calls.bookings).toEqual([
    { serviceId: 'beard', barberId: 'barber-sam', date: TUESDAY, startTime: '11:00' },
  ]);
  expect(calls.weeks[0].searchParams.get('from')).toBe(MONDAY);
  await expectConfirmation(page);

  // It reads the appointment again, so opening the link again (or a refresh) shows the same page.
  await page.goto('/customer/book/confirmed/appointment-1?testRole=CUSTOMER');
  await expectConfirmation(page);

  await page.getByRole('link', { name: 'Book another appointment' }).click();
  await expect(page).toHaveURL(/\/customer\/book$/);
  await expect(summary(page)).toContainText('No service chosen yet');
});

async function expectConfirmation(page: Page) {
  await expect(page).toHaveTitle(/Booking confirmed/);
  await expect(page.getByText('Booking confirmed', { exact: true })).toBeVisible();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText("You're all set, Alex.");
  await expect(page.getByText(/See you Tuesday, January 5, 2027 at 11:00\sa\.m\./)).toBeVisible();
  const card = page.locator('section.appointment');
  await expect(card.getByRole('heading', { level: 2 })).toHaveText('Beard trim with Sam Fade');
  await expect(card).toContainText('Jan 5, 2027');
  await expect(card).toContainText(/11:00\sa\.m\. · 30 min/);
  await expect(card).toContainText('$25.00 before tax');
  await expect(card).toContainText('3678 Ch. de Chambly, Longueuil, QC J4L 1N8');
  await expect(page.getByRole('status')).toContainText(
    'Confirmation invoice INV-1049 sent to alex@example.com',
  );
  // 25.00 + GST 1.25 + QST 2.49
  await expect(page.getByText(/Estimated total \$28\.74 \(tax included\)/)).toBeVisible();
}

test('No preference shows everyone’s times and books the first barber free at that time', async ({
  page,
}) => {
  const calls = await mockBookingApis(page);
  await page.goto('/customer/book?serviceId=haircut&testRole=CUSTOMER');

  await page.getByRole('radio', { name: /No preference/ }).check();
  await expect(page.getByRole('radio', { name: /Tue.*5.*Selected/ })).toBeChecked();
  // Sam's morning and Léa's afternoon, together.
  await expect(page.getByText('Morning', { exact: true })).toBeVisible();
  await expect(page.getByText('Afternoon', { exact: true })).toBeVisible();
  await expect(summary(page)).toContainText('with the first available barber');

  await time(page, /^2:00\sp\.m\.$/).check();
  await expect(summary(page)).toContainText('with Léa Curl · 30 min');
  await page.getByRole('button', { name: 'Confirm booking' }).click();

  await expect(page).toHaveURL(/\/customer\/book\/confirmed\//);
  await expect(page.locator('section.appointment h2')).toHaveText('Haircut with Léa Curl');
  expect(calls.bookings[0]).toMatchObject({ barberId: 'barber-lea', startTime: '14:00' });
});

test('a failed Confirm keeps every choice so the customer can try again', async ({ page }) => {
  const calls = await mockBookingApis(page, true);
  await page.goto(
    `/customer/book?serviceId=haircut&barberId=barber-sam&date=${TUESDAY}&time=11:00&testRole=CUSTOMER`,
  );
  await expect(time(page, /^11:00\sa\.m\.$/)).toBeChecked(); // the URL brings the choices back

  await page.getByRole('button', { name: 'Confirm booking' }).click();

  await expect(summary(page).getByRole('alert')).toHaveText(
    "We couldn't book this time. Your choices are kept: pick another time or try again.",
  );
  await expect(page).toHaveURL(/\/customer\/book\?/);
  await expect(page.getByRole('radio', { name: /^Haircut/ })).toBeChecked();
  await expect(page.getByRole('radio', { name: /Sam Fade/ })).toBeChecked();
  await expect(time(page, /^11:00\sa\.m\.$/)).toBeChecked();

  await page.getByRole('button', { name: 'Confirm booking' }).click();
  await expect(page).toHaveURL(/\/customer\/book\/confirmed\/appointment-2$/);
  expect(calls.bookings.map((b) => b.startTime)).toEqual(['11:00', '11:00']);
});

test('the confirmation page of an appointment that isn’t yours says it can’t be found', async ({
  page,
}) => {
  await mockBookingApis(page);
  await page.goto('/customer/book/confirmed/someone-elses-appointment?testRole=CUSTOMER');

  await expect(
    page.getByRole('heading', { name: "We couldn't find this appointment" }),
  ).toBeVisible();
  await expect(page.getByText("You're all set")).toHaveCount(0);
  await page.locator('app-empty-state').getByRole('link', { name: 'Book an appointment' }).click();
  await expect(page).toHaveURL(/\/customer\/book$/);
});

test('the customer moves between weeks and clears the selection', async ({ page }) => {
  const calls = await mockBookingApis(page);
  await page.goto('/customer/book?serviceId=haircut&barberId=barber-sam&testRole=CUSTOMER');

  await page.getByRole('button', { name: 'Next week' }).click();
  await expect(page.getByText('Week of Jan 11, 2027')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Previous week' })).toBeEnabled();
  await page.getByRole('radio', { name: /Mon.*11.*Open/ }).check();
  await time(page, /^10:00\sa\.m\.$/).check();
  await expect(summary(page)).toContainText('Monday, January 11, 2027');
  expect(calls.weeks.at(-1)?.searchParams.get('from')).toBe(NEXT_MONDAY);

  await summary(page).getByRole('button', { name: 'Clear selection' }).click();
  await expect(summary(page)).toContainText('No service chosen yet');
  await expect(page.getByRole('button', { name: 'Confirm booking' })).toBeDisabled();
  await expect(page).toHaveURL(/\/customer\/book$/);
});

test('when the invoice can’t be emailed, the booking is still confirmed and the customer is told', async ({
  page,
}) => {
  await mockBookingApis(page);
  await page.route('**/api/v1/invoices/appointments/*', (route) =>
    route.fulfill({
      json: { invoiceNumber: 'INV-1049', email: 'alex@example.com', emailStatus: 'FAILED' },
    }),
  );
  await page.goto('/customer/book?serviceId=haircut&barberId=barber-sam&testRole=CUSTOMER');
  await time(page, /^11:00\sa\.m\.$/).check();
  await page.getByRole('button', { name: 'Confirm booking' }).click();

  await expect(page.getByText('Booking confirmed', { exact: true })).toBeVisible();
  const notice = page.getByRole('status');
  await expect(notice).toContainText("We couldn't email your confirmation invoice.");
  await expect(notice).toContainText('Your booking is still confirmed.');
  await expect(notice).not.toContainText('INV-1049');
});

test('the invoice message changes from sending to sent without a refresh', async ({ page }) => {
  await mockBookingApis(page);
  let emailStatus = 'PENDING';
  await page.route('**/api/v1/invoices/appointments/*', (route) =>
    route.fulfill({ json: { invoiceNumber: 'INV-1049', email: 'alex@example.com', emailStatus } }),
  );
  await page.goto('/customer/book?serviceId=haircut&barberId=barber-sam&testRole=CUSTOMER');
  await time(page, /^11:00\sa\.m\.$/).check();
  await page.getByRole('button', { name: 'Confirm booking' }).click();

  const notice = page.getByRole('status');
  await expect(notice).toContainText('Sending confirmation invoice INV-1049 to alex@example.com');
  emailStatus = 'SENT';
  await expect(notice).toContainText('Confirmation invoice INV-1049 sent to alex@example.com');
});

test('the booking and confirmation pages are in French', async ({ page }) => {
  await page.addInitScript(() => localStorage.setItem('mcbh.language', 'fr'));
  await mockBookingApis(page);
  await page.goto('/customer/book?serviceId=haircut&barberId=barber-sam&testRole=CUSTOMER');

  await expect(page.getByRole('heading', { name: 'Prendre rendez-vous', level: 1 })).toBeVisible();
  await expect(page.getByText('Semaine du 4 janv. 2027')).toBeVisible();
  await time(page, /^11 h 00$/).check();
  await expect(summary(page)).toContainText('mardi 5 janvier 2027');
  await expect(summary(page)).toContainText('avec Sam Fade · 30 min');
  await expect(summary(page)).toContainText('TPS 5 %');
  await expect(summary(page)).toContainText('TVQ 9,975 %');
  await page.getByRole('button', { name: 'Confirmer le rendez-vous' }).click();

  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Tout est prêt, Alex.');
  await expect(page.getByText('Rendez-vous confirmé', { exact: true })).toBeVisible();
  await expect(page.getByText('À bientôt le mardi 5 janvier 2027 à 11 h 00.')).toBeVisible();
  const card = page.locator('section.appointment');
  await expect(card.getByRole('heading', { level: 2 })).toHaveText('Haircut avec Sam Fade');
  await expect(card).toContainText('11 h 00 · 30 min');
  await expect(card).toContainText(/35,00\s\$ avant taxes/);
  await expect(page.getByRole('status')).toContainText(
    'Facture de confirmation INV-1049 envoyée à alex@example.com',
  );
  await expect(page.getByText(/Total estimé 40,24\s\$ \(taxes incluses\)/)).toBeVisible();
  await expect(page.getByRole('link', { name: 'Prendre un autre rendez-vous' })).toBeVisible();
});

test('a customer chooses the barber with the keyboard', async ({ page }) => {
  await mockBookingApis(page);
  await page.goto('/customer/book?serviceId=haircut&testRole=CUSTOMER');

  const noPreference = page.getByRole('radio', { name: /No preference/ });
  await noPreference.focus();
  await page.keyboard.press('Space');
  await expect(noPreference).toBeChecked();
  await page.keyboard.press('ArrowRight'); // arrow keys move inside the radio group
  await expect(page.getByRole('radio', { name: /Sam Fade/ })).toBeChecked();
  await expect(page).toHaveURL(/barberId=barber-sam/);
});

test('the customer sees a message when no barber offers the service', async ({ page }) => {
  await mockBookingApis(page);
  await page.route('**/api/v1/barbers/active*', (route) => route.fulfill({ json: [lea] }));
  await page.goto('/customer/book?serviceId=beard&testRole=CUSTOMER');

  await expect(page.getByText('No barber offers this service right now.')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Confirm booking' })).toBeDisabled();
});
