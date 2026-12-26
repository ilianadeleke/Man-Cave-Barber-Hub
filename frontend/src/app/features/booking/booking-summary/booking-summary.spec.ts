import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { ShopInfoService } from '../../../core/billing/shop-info.service';
import { BookingSummary, ConfirmState, SummaryView } from './booking-summary';

const empty: SummaryView = {
  serviceName: null,
  durationMinutes: null,
  barberName: null,
  anyBarber: false,
  barberPhoto: null,
  barberInitials: null,
  date: null,
  slot: null,
  price: null,
  rates: null,
};
const chosen: SummaryView = {
  serviceName: 'Haircut',
  durationMinutes: 30,
  barberName: 'Sam Fade',
  anyBarber: false,
  barberPhoto: null,
  barberInitials: 'SF',
  date: '2027-01-05',
  slot: { barberId: 'sam', barberName: 'Sam Fade', startTime: '11:00', endTime: '11:30' },
  price: { subtotal: 35, gst: 1.75, qst: 3.49, total: 40.24 },
  rates: { gstRate: 5, qstRate: 9.975 },
};

describe('BookingSummary', () => {
  let fixture: ComponentFixture<BookingSummary>;

  async function render(
    view: SummaryView,
    state: ConfirmState = { status: 'idle' },
    canConfirm = true,
  ) {
    TestBed.configureTestingModule({ providers: [provideTranslateService()] });
    TestBed.inject(ShopInfoService).set({
      businessName: 'Man Cave Barber Studio',
      phone: '+15146042040',
      street: '3678 Ch. de Chambly',
      city: 'Longueuil',
      province: 'QC',
      postalCode: 'J4L 1N8',
    });
    fixture = TestBed.createComponent(BookingSummary);
    fixture.componentRef.setInput('view', view);
    fixture.componentRef.setInput('state', state);
    fixture.componentRef.setInput('canConfirm', canConfirm);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  const buttons = (el: HTMLElement) => el.querySelectorAll<HTMLButtonElement>('button');

  it('says nothing is chosen yet and cannot confirm', async () => {
    const el = await render(empty, { status: 'idle' }, false);
    expect(el.textContent).toContain('booking.summary.noService');
    expect(el.textContent).toContain('booking.summary.notChosen');
    expect(el.textContent).not.toContain('booking.summary.subtotal');
    expect(buttons(el)[0].disabled).toBe(true);
  });

  it('shows the service, barber, date, time, place and price with taxes', async () => {
    const el = await render(chosen);
    const text = el.textContent;
    expect(text).toContain('Haircut');
    expect(text).toContain('booking.summary.withBarber');
    expect(text).toContain('booking.summary.where');
    expect(text).toContain('3678 Ch. de Chambly');
    expect(text).toContain('booking.summary.gst');
    expect(text).toContain('booking.summary.qst');
    expect(text).toContain('booking.summary.total');
    expect(text).toContain('40.24');
    expect(el.querySelector('.initials')?.textContent).toContain('SF');
  });

  it('shows the total before tax when no rates are saved', async () => {
    const el = await render({
      ...chosen,
      rates: null,
      price: { subtotal: 35, gst: null, qst: null, total: 35 },
    });
    expect(el.textContent).toContain('booking.summary.totalBeforeTax');
    expect(el.textContent).not.toContain('booking.summary.gst');
  });

  it('emits confirmed and cleared', async () => {
    const el = await render(chosen);
    const confirmed = vi.fn();
    const cleared = vi.fn();
    fixture.componentInstance.confirmed.subscribe(confirmed);
    fixture.componentInstance.cleared.subscribe(cleared);

    buttons(el)[0].click();
    buttons(el)[1].click();

    expect(confirmed).toHaveBeenCalledTimes(1);
    expect(cleared).toHaveBeenCalledTimes(1);
  });

  it('shows Confirming and the error message', async () => {
    let el = await render(chosen, { status: 'saving' }, false);
    expect(buttons(el)[0].textContent).toContain('booking.summary.confirming');

    fixture.componentRef.setInput('state', {
      status: 'error',
      messageKey: 'booking.errors.saveFailed',
    });
    await fixture.whenStable();
    el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('[role="alert"]')?.textContent).toContain('booking.errors.saveFailed');
  });
});
