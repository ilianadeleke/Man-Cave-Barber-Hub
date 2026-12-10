export interface InvoiceRates {
  gstRate: number;
  qstRate: number;
}

export interface InvoiceTotals {
  subtotal: number;
  gst: number;
  qst: number;
  total: number;
}

/**
 * Taxes for one invoice, in dollars.
 * GST and QST are each charged on the price before tax and rounded to the cent (half up).
 * Works in cents and thousandths of a percent so 9.975% does not hit floating-point errors.
 */
export function calculateInvoice(subtotal: number, rates: InvoiceRates): InvoiceTotals {
  const subtotalCents = Math.round(subtotal * 100);
  const percentOf = (percent: number) =>
    Math.round((subtotalCents * Math.round(percent * 1000)) / 100_000);

  const gstCents = percentOf(rates.gstRate);
  const qstCents = percentOf(rates.qstRate);

  return {
    subtotal: subtotalCents / 100,
    gst: gstCents / 100,
    qst: qstCents / 100,
    total: (subtotalCents + gstCents + qstCents) / 100,
  };
}

/** "INV" becomes "INV-1049"; a prefix that already ends with a dash is kept as is. */
export function invoiceNumber(prefix: string, sequence: number): string {
  return `${prefix.endsWith('-') ? prefix : `${prefix}-`}${sequence}`;
}
