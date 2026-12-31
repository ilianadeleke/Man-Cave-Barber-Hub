package com.mancave.barberhub.billing.businesslayer.invoices;

import com.mancave.barberhub.billing.dataaccesslayer.invoices.EmailStatus;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.InvoiceRepository;
import com.mancave.barberhub.billing.dataaccesslayer.settings.ShopBillingSettings;
import com.mancave.barberhub.billing.dataaccesslayer.settings.ShopBillingSettingsRepository;
import com.mancave.barberhub.billing.presentationlayer.invoices.InvoiceRequestDTO;
import com.mancave.barberhub.billing.utils.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class InvoiceWriter {

    static final String SETTINGS_MISSING = "error.invoices.settingsMissing";
    static final String NOT_FOUND = "error.invoices.notFound";

    private final InvoiceRepository invoices;
    private final ShopBillingSettingsRepository settingsRepository;
    private final Clock clock;

    @Transactional
    public Invoice save(InvoiceRequestDTO request, String language) {
        ShopBillingSettings shop = settingsRepository.findById(ShopBillingSettings.SINGLETON_ID)
                .orElseThrow(() -> new NotFoundException(SETTINGS_MISSING));
        InvoiceTotals totals = InvoiceTotals.of(request.price(), shop.getGstRate(), shop.getQstRate());

        return invoices.saveAndFlush(Invoice.builder()
                .invoiceId(UUID.randomUUID())
                .invoiceNumber(number(shop.getInvoicePrefix(), invoices.nextNumber()))
                .appointmentId(request.appointmentId())
                .customerSub(request.customerSub())
                .customerName(blankToNull(request.customerName()))
                .customerEmail(blankToNull(request.customerEmail()))
                .language(language)
                .appointmentDate(request.date())
                .startTime(request.startTime())
                .durationMinutes(request.durationMinutes())
                .barberName(request.barberName())
                .serviceName(request.serviceName())
                .price(totals.subtotal())
                .gstRate(shop.getGstRate())
                .qstRate(shop.getQstRate())
                .gstAmount(totals.gst())
                .qstAmount(totals.qst())
                .total(totals.total())
                .shopName(shop.getBusinessName())
                .shopEmail(shop.getEmail())
                .shopPhone(shop.getPhone())
                .shopAddress("%s, %s, %s %s".formatted(
                        shop.getStreet(), shop.getCity(), shop.getProvince(), shop.getPostalCode()))
                .gstNumber(shop.getGstNumber())
                .qstNumber(shop.getQstNumber())
                .note(shop.getInvoiceNote())
                .emailStatus(EmailStatus.PENDING)
                .createdAt(clock.instant())
                .build());
    }

    @Transactional
    public Invoice recordDelivery(UUID invoiceId, boolean sent) {
        Invoice invoice = invoices.findById(invoiceId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (sent) {
            invoice.markEmailSent(clock.instant());
        } else {
            invoice.markEmailFailed();
        }
        return invoice;
    }

    @Transactional
    public Invoice recordResend(UUID invoiceId, String recipient) {
        Invoice invoice = invoices.findById(invoiceId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        invoice.markEmailResent(recipient, clock.instant());
        return invoice;
    }

    @Transactional
    public void recordFailedResend(UUID invoiceId) {
        invoices.findById(invoiceId)
                .filter(invoice -> invoice.getEmailStatus() != EmailStatus.SENT)
                .ifPresent(Invoice::markEmailFailed);
    }

    static String number(String prefix, long sequence) {
        return (prefix.endsWith("-") ? prefix : prefix + "-") + sequence;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
