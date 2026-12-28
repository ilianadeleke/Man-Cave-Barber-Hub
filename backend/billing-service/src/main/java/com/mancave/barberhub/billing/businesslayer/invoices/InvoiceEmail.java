package com.mancave.barberhub.billing.businesslayer.invoices;

import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class InvoiceEmail {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)}}");

    private final InvoiceText text;
    private final String appUrl;
    private final String htmlTemplate;
    private final String textTemplate;

    public InvoiceEmail(InvoiceText text, @Value("${APP_URL:http://localhost:4200}") String appUrl) throws IOException {
        this.text = text;
        this.appUrl = appUrl;
        this.htmlTemplate = read("email/invoice.html");
        this.textTemplate = read("email/invoice.txt");
    }

    public EmailMessage compose(Invoice invoice, byte[] pdf) {
        return compose(invoice, invoice.getCustomerEmail(), "invoice-" + invoice.getInvoiceId(), pdf);
    }

    public EmailMessage composeResend(Invoice invoice, String recipient, byte[] pdf) {
        return compose(invoice, recipient,
                "invoice-" + invoice.getInvoiceId() + "-resend-" + UUID.randomUUID(), pdf);
    }

    private EmailMessage compose(Invoice invoice, String recipient, String idempotencyKey, byte[] pdf) {
        Map<String, String> values = values(invoice);
        return new EmailMessage(
                idempotencyKey,
                invoice.getShopName(),
                invoice.getShopEmail(),
                recipient,
                text.get(invoice, "email.subject", invoice.getInvoiceNumber()),
                fill(htmlTemplate, values, true),
                fill(textTemplate, values, false),
                invoice.getInvoiceNumber() + ".pdf",
                pdf);
    }

    private Map<String, String> values(Invoice invoice) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("language", invoice.getLanguage());
        values.put("subject", text.get(invoice, "email.subject", invoice.getInvoiceNumber()));
        values.put("greeting", invoice.getCustomerName() == null
                ? text.get(invoice, "email.greeting")
                : text.get(invoice, "email.greetingWithName", invoice.getCustomerName().split(" ")[0]));
        values.put("intro", text.get(invoice, "email.intro"));
        values.put("dateLabel", text.get(invoice, "email.date"));
        values.put("date", text.dateAndTime(invoice));
        values.put("barberLabel", text.get(invoice, "email.barber"));
        values.put("barber", invoice.getBarberName());
        values.put("serviceLabel", text.get(invoice, "email.service"));
        values.put("service", text.service(invoice));
        values.put("whereLabel", text.get(invoice, "email.where"));
        values.put("where", invoice.getShopAddress());
        values.put("serviceName", invoice.getServiceName());
        values.put("price", text.money(invoice, invoice.getPrice()));
        values.put("gstLabel", text.taxLabel(invoice, "gst", invoice.getGstRate()));
        values.put("gst", text.money(invoice, invoice.getGstAmount()));
        values.put("qstLabel", text.taxLabel(invoice, "qst", invoice.getQstRate()));
        values.put("qst", text.money(invoice, invoice.getQstAmount()));
        values.put("totalLabel", text.get(invoice, "total"));
        values.put("total", text.money(invoice, invoice.getTotal()));
        values.put("payment", text.get(invoice, "email.payment"));
        values.put("attached", text.get(invoice, "email.attached", invoice.getInvoiceNumber() + ".pdf"));
        values.put("viewBooking", text.get(invoice, "email.viewBooking"));
        values.put("bookingUrl", appUrl + "/customer/book/confirmed/" + invoice.getAppointmentId());
        values.put("shopName", invoice.getShopName());
        values.put("contact", text.get(invoice, "contact", text.phone(invoice)));
        return values;
    }

    private static String fill(String template, Map<String, String> values, boolean html) {
        return PLACEHOLDER.matcher(template).replaceAll(match -> {
            String value = values.get(match.group(1));
            return Matcher.quoteReplacement(html ? HtmlUtils.htmlEscape(value, "UTF-8") : value);
        });
    }

    private static String read(String path) throws IOException {
        return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
    }
}
