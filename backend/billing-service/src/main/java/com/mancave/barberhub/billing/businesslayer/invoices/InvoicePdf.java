package com.mancave.barberhub.billing.businesslayer.invoices;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPCellEvent;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;
import lombok.RequiredArgsConstructor;
import org.librepdf.openpdf.fonts.Liberation;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

@Component
@RequiredArgsConstructor
public class InvoicePdf {

    private static final Color INK = new Color(0x11, 0x11, 0x10);
    private static final Color MUTED = new Color(0x57, 0x54, 0x4E);
    private static final Color PANEL = new Color(0xF5, 0xF3, 0xEF);
    private static final Color LINE = new Color(0xE8, 0xE5, 0xDE);
    private static final Color BADGE = new Color(0xFD, 0xEE, 0xD9);
    private static final Color BADGE_TEXT = new Color(0x7A, 0x45, 0x00);
    private static final float MARGIN = 54;

    private final InvoiceText text;

    public byte[] render(Invoice invoice) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Document document = new Document(PageSize.LETTER, MARGIN, MARGIN, MARGIN, MARGIN)) {
            PdfWriter.getInstance(document, out);
            document.addTitle(text.get(invoice, "title", invoice.getInvoiceNumber()));
            document.addAuthor(invoice.getShopName());
            document.open();
            document.add(heading(invoice));
            document.add(details(invoice));
            document.add(amounts(invoice));
            document.add(footer(invoice));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return out.toByteArray();
    }

    private PdfPTable heading(Invoice invoice) throws IOException {
        PdfPTable table = table(68, 32);
        PdfPCell title = cell(new Phrase(""));
        title.addElement(new Paragraph(text.get(invoice, "title", invoice.getInvoiceNumber()), bold(20, INK)));
        Paragraph shop = new Paragraph(invoice.getShopName() + " · " + invoice.getShopAddress(), regular(9, MUTED));
        shop.setSpacingBefore(4);
        title.addElement(shop);
        table.addCell(title);

        PdfPCell badge = cell(new Phrase(text.get(invoice, "paymentDue"), regular(9, BADGE_TEXT)));
        badge.setHorizontalAlignment(Element.ALIGN_CENTER);
        badge.setPadding(6);
        badge.setPaddingTop(4);
        badge.setPaddingBottom(7);
        badge.setCellEvent(rounded(BADGE, 10));
        PdfPTable pill = new PdfPTable(1);
        pill.setWidthPercentage(100);
        pill.addCell(badge);
        PdfPCell right = cell(new Phrase(""));
        right.addElement(pill);
        right.setPaddingTop(6);
        table.addCell(right);
        return table;
    }

    private PdfPTable details(Invoice invoice) throws IOException {
        PdfPTable table = table(42, 28, 30);
        table.setSpacingBefore(20);
        table.addCell(detail(text.get(invoice, "date"), text.dateAndTime(invoice)));
        table.addCell(detail(text.get(invoice, "barber"), invoice.getBarberName()));
        table.addCell(invoice.getCustomerName() == null
                ? cell(new Phrase(""))
                : detail(text.get(invoice, "client"), invoice.getCustomerName()));
        return table;
    }

    private PdfPCell detail(String label, String value) throws IOException {
        PdfPCell cell = cell(new Phrase(""));
        cell.addElement(new Paragraph(label, regular(8, MUTED)));
        cell.addElement(new Paragraph(value, regular(11, INK)));
        cell.setPaddingRight(8);
        return cell;
    }

    private PdfPTable amounts(Invoice invoice) throws IOException {
        PdfPTable rows = table(60, 40);
        row(rows, text.service(invoice), text.money(invoice, invoice.getPrice()));
        row(rows, text.taxLabel(invoice, "gst", invoice.getGstRate()), text.money(invoice, invoice.getGstAmount()));
        row(rows, text.taxLabel(invoice, "qst", invoice.getQstRate()), text.money(invoice, invoice.getQstAmount()));
        total(rows, text.get(invoice, "total"), text.money(invoice, invoice.getTotal()));
        row(rows, text.get(invoice, "payment"), text.get(invoice, "payment.inShop"));
        row(rows, text.get(invoice, "noteLabel"), text.get(invoice, "estimate"));

        PdfPCell panel = new PdfPCell(rows);
        panel.setBorder(Rectangle.NO_BORDER);
        panel.setPadding(14);
        panel.setCellEvent(rounded(PANEL, 8));
        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(100);
        table.setSpacingBefore(20);
        table.addCell(panel);
        return table;
    }

    private void row(PdfPTable table, String label, String value) throws IOException {
        table.addCell(amount(label, regular(11, MUTED), Element.ALIGN_LEFT));
        table.addCell(amount(value, regular(11, INK), Element.ALIGN_RIGHT));
    }

    private void total(PdfPTable table, String label, String value) throws IOException {
        PdfPCell left = amount(label, bold(14, INK), Element.ALIGN_LEFT);
        PdfPCell right = amount(value, bold(14, INK), Element.ALIGN_RIGHT);
        for (PdfPCell cell : new PdfPCell[]{left, right}) {
            cell.setBorder(Rectangle.TOP);
            cell.setBorderColor(LINE);
            cell.setPaddingTop(9);
            table.addCell(cell);
        }
    }

    private static PdfPCell amount(String value, Font font, int alignment) {
        PdfPCell cell = cell(new Phrase(value, font));
        cell.setHorizontalAlignment(alignment);
        cell.setPaddingTop(5);
        cell.setPaddingBottom(7);
        return cell;
    }

    private Paragraph footer(Invoice invoice) throws IOException {
        StringBuilder lines = new StringBuilder(text.get(invoice, "contact", text.phone(invoice)));
        if (invoice.getGstNumber() != null) {
            lines.append('\n').append(text.get(invoice, "gstNumber", invoice.getGstNumber()));
        }
        if (invoice.getQstNumber() != null) {
            lines.append('\n').append(text.get(invoice, "qstNumber", invoice.getQstNumber()));
        }
        if (invoice.getNote() != null) {
            lines.append("\n\n").append(invoice.getNote());
        }
        Paragraph footer = new Paragraph(lines.toString(), regular(9, MUTED));
        footer.setSpacingBefore(18);
        footer.setLeading(14);
        return footer;
    }

    private static PdfPTable table(float... widths) {
        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(100);
        return table;
    }

    private static PdfPCell cell(Phrase phrase) {
        PdfPCell cell = new PdfPCell(phrase);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(0);
        return cell;
    }

    private static PdfPCellEvent rounded(Color color, float radius) {
        return (cell, position, canvases) -> {
            PdfContentByte canvas = canvases[PdfPTable.BACKGROUNDCANVAS];
            canvas.saveState();
            canvas.setColorFill(color);
            canvas.roundRectangle(position.getLeft(), position.getBottom(), position.getWidth(),
                    position.getHeight(), radius);
            canvas.fill();
            canvas.restoreState();
        };
    }

    private static Font regular(float size, Color color) throws IOException {
        return styled(Liberation.SANS, size, color);
    }

    private static Font bold(float size, Color color) throws IOException {
        return styled(Liberation.SANS_BOLD, size, color);
    }

    private static Font styled(Liberation family, float size, Color color) throws IOException {
        Font font = family.create();
        font.setSize(size);
        font.setColor(color);
        return font;
    }
}
