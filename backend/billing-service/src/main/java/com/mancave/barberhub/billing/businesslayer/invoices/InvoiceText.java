package com.mancave.barberhub.billing.businesslayer.invoices;

import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component
@RequiredArgsConstructor
public class InvoiceText {

    private static final DateTimeFormatter ENGLISH =
            DateTimeFormatter.ofPattern("EEE, MMM d, yyyy '·' h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter FRENCH =
            DateTimeFormatter.ofPattern("EEE d MMM yyyy '·' H 'h' mm", Locale.CANADA_FRENCH);

    private final MessageSource messages;

    public String get(Invoice invoice, String key, Object... args) {
        return messages.getMessage("invoice." + key, args.length == 0 ? null : args, locale(invoice));
    }

    public String dateAndTime(Invoice invoice) {
        return invoice.getAppointmentDate().atTime(invoice.getStartTime())
                .format(isFrench(invoice) ? FRENCH : ENGLISH);
    }

    public String money(Invoice invoice, BigDecimal amount) {
        return NumberFormat.getCurrencyInstance(locale(invoice)).format(amount);
    }

    public String taxLabel(Invoice invoice, String key, BigDecimal rate) {
        NumberFormat format = NumberFormat.getNumberInstance(locale(invoice));
        format.setMaximumFractionDigits(3);
        return get(invoice, key, format.format(rate));
    }

    public String service(Invoice invoice) {
        return get(invoice, "service.duration", invoice.getServiceName(), String.valueOf(invoice.getDurationMinutes()));
    }

    public String phone(Invoice invoice) {
        return invoice.getShopPhone().replaceFirst("^\\+1(\\d{3})(\\d{3})(\\d{4})$", "($1) $2-$3");
    }

    private static Locale locale(Invoice invoice) {
        return isFrench(invoice) ? Locale.CANADA_FRENCH : Locale.CANADA;
    }

    private static boolean isFrench(Invoice invoice) {
        return "fr".equals(invoice.getLanguage());
    }
}
