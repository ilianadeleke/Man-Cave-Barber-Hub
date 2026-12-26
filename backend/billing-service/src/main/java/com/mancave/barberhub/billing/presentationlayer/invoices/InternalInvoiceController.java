package com.mancave.barberhub.billing.presentationlayer.invoices;

import com.mancave.barberhub.billing.businesslayer.invoices.InvoiceService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

@RestController
@RequestMapping("/internal/invoices")
public class InternalInvoiceController {

    private final InvoiceService invoiceService;
    private final String key;

    public InternalInvoiceController(InvoiceService invoiceService, @Value("${SHOP02_INTERNAL_KEY:}") String key) {
        this.invoiceService = invoiceService;
        this.key = key;
    }

    @PostMapping
    public ResponseEntity<InvoiceDeliveryDTO> create(
            @RequestHeader(value = "X-Shop02-Key", required = false) String supplied,
            @Valid @RequestBody InvoiceRequestDTO request,
            Locale locale) {
        if (key.isBlank()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        if (!validKey(supplied)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(invoiceService.create(request, locale));
    }

    private boolean validKey(String supplied) {
        return supplied != null && MessageDigest.isEqual(
                key.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8));
    }
}
