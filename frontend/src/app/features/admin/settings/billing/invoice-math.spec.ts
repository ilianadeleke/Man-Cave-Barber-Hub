import { calculateInvoice, invoiceNumber } from './invoice-math';

describe('calculateInvoice', () => {
  const quebec = { gstRate: 5, qstRate: 9.975 };

  it('charges GST and QST on the price before tax', () => {
    expect(calculateInvoice(35, quebec)).toEqual({
      subtotal: 35,
      gst: 1.75,
      qst: 3.49, // 3.49125
      total: 40.24,
    });
  });

  it('rounds each tax half up to the cent', () => {
    // 30.10 x 9.975% = 3.002475 -> 3.00 ; 45 x 9.975% = 4.48875 -> 4.49
    expect(calculateInvoice(30.1, quebec).qst).toBe(3);
    expect(calculateInvoice(45, quebec).qst).toBe(4.49);
  });

  it('handles a shop with no taxes', () => {
    expect(calculateInvoice(20, { gstRate: 0, qstRate: 0 }).total).toBe(20);
  });
});

describe('invoiceNumber', () => {
  it('adds a dash after the prefix', () => {
    expect(invoiceNumber('INV', 1049)).toBe('INV-1049');
    expect(invoiceNumber('MCB-', 7)).toBe('MCB-7');
  });
});
