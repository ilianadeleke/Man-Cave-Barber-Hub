package com.mancave.barberhub.billing.businesslayer.invoices;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.EmailStatus;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceContentTest {

    private static final UUID APPOINTMENT = UUID.fromString("33333333-3333-4333-8333-333333333333");

    private InvoicePdf pdf;
    private InvoiceEmail email;

    @BeforeEach
    void setUp() throws IOException {
        ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
        messages.setBasename("messages");
        messages.setDefaultEncoding("UTF-8");
        messages.setFallbackToSystemLocale(false);
        InvoiceText text = new InvoiceText(messages);
        pdf = new InvoicePdf(text);
        email = new InvoiceEmail(text, "https://app.example.com");
    }

    private static Invoice.InvoiceBuilder invoice(String language) {
        return Invoice.builder()
                .invoiceId(UUID.fromString("44444444-4444-4444-8444-444444444444"))
                .invoiceNumber("INV-1049").appointmentId(APPOINTMENT)
                .customerSub("auth0|customer").customerName("Alex Martin").customerEmail("alex@example.com")
                .language(language)
                .appointmentDate(LocalDate.of(2026, 10, 29)).startTime(LocalTime.of(10, 0)).durationMinutes(30)
                .barberName("Emiliano").serviceName("Classic Haircut")
                .price(new BigDecimal("30.00"))
                .gstRate(new BigDecimal("5.000")).qstRate(new BigDecimal("9.975"))
                .gstAmount(new BigDecimal("1.50")).qstAmount(new BigDecimal("2.99")).total(new BigDecimal("34.49"))
                .shopName("Man Cave Barber Studio").shopPhone("+15146042040")
                .shopAddress("3678 Ch. de Chambly, Longueuil, QC J4L 1N8")
                .emailStatus(EmailStatus.PENDING).createdAt(Instant.parse("2026-10-20T14:00:00Z"));
    }

    private String pdfText(Invoice invoice) throws IOException {
        byte[] bytes = pdf.render(invoice);
        Path folder = Files.createDirectories(Path.of("build", "sample-invoices"));
        Files.write(folder.resolve(invoice.getLanguage() + ".pdf"), bytes);
        Files.writeString(folder.resolve(invoice.getLanguage() + ".html"), email.compose(invoice, bytes).html());
        try (PdfReader reader = new PdfReader(bytes)) {
            assertThat(reader.getNumberOfPages()).isEqualTo(1);
            return new PdfTextExtractor(reader).getTextFromPage(1).replaceAll("[\\s\\u00A0\\u202F]+", " ");
        }
    }

    @Test
    void pdf_showsEverythingTheCustomerNeeds() throws IOException {
        assertThat(pdfText(invoice("en").build())).contains("Invoice INV-1049", "Payment due in shop",
                "Thu, Oct 29, 2026 · 10:00 AM", "Emiliano", "Alex Martin", "Classic Haircut (30 min)", "$30.00",
                "GST 5%", "$1.50", "QST 9.975%", "$2.99", "Estimated total", "$34.49", "In the shop (cash or card)")
                .doesNotContain("GST no.", "null");
    }

    @Test
    void pdf_inFrench_withTaxNumbers() throws IOException {
        Invoice invoice = invoice("fr").serviceName("Coupe dégradée").gstNumber("123456789RT0001")
                .qstNumber("1234567890TQ0001").note("Merci et à bientôt!").build();

        assertThat(pdfText(invoice)).contains("Facture INV-1049", "10 h 00", "Coupe dégradée", "TPS 5 %",
                "TVQ 9,975 %", "Total estimé", "34,49 $", "123456789RT0001", "1234567890TQ0001",
                "Merci et à bientôt!");
    }

    @Test
    void email_hasTheInvoiceAttachedAndLinksToTheBooking() {
        EmailMessage message = email.compose(invoice("en").shopEmail("owner@example.com").build(), new byte[]{1});

        assertThat(message.to()).isEqualTo("alex@example.com");
        assertThat(message.replyTo()).isEqualTo("owner@example.com");
        assertThat(message.subject()).isEqualTo("Booking confirmed – your invoice INV-1049");
        assertThat(message.attachmentName()).isEqualTo("INV-1049.pdf");
        assertThat(message.html()).contains("You’re booked, Alex.", "$34.49",
                "https://app.example.com/customer/book/confirmed/" + APPOINTMENT).doesNotContain("{{");
        assertThat(message.text()).contains("Estimated total: $34.49").doesNotContain("{{");
    }

    @Test
    void email_escapesNamesInHtml_andWorksWithoutAName() {
        EmailMessage escaped = email.compose(invoice("en").barberName("Sam & <b>Co</b>").build(), new byte[0]);
        EmailMessage unnamed = email.compose(invoice("fr").customerName(null).build(), new byte[0]);

        assertThat(escaped.html()).contains("Sam &amp; &lt;b&gt;Co&lt;/b&gt;").doesNotContain("<b>Co");
        assertThat(escaped.text()).contains("Sam & <b>Co</b>");
        assertThat(unnamed.html()).contains("C&#39;est réservé.").doesNotContain("null");
    }
}
