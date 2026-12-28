package com.mancave.barberhub.billing.presentationlayer.invoices;

import com.mancave.barberhub.billing.businesslayer.invoices.InvoiceResendService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/invoices")
@RequiredArgsConstructor
public class AdminInvoiceController {

    private final InvoiceResendService resendService;

    @GetMapping
    public InvoiceSearchDTO search(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return resendService.search(search, date);
    }

    @PostMapping("/{invoiceId}/resend")
    public InvoiceSummaryDTO resend(@PathVariable UUID invoiceId,
                                    @Valid @RequestBody ResendInvoiceRequestDTO request) {
        return resendService.resend(invoiceId, request.email());
    }
}
