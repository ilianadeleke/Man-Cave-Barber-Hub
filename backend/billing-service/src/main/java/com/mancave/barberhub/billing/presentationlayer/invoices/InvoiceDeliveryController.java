package com.mancave.barberhub.billing.presentationlayer.invoices;

import com.mancave.barberhub.billing.businesslayer.invoices.InvoiceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/invoices/appointments")
@RequiredArgsConstructor
public class InvoiceDeliveryController {

    private final InvoiceService invoiceService;

    @GetMapping("/{appointmentId}")
    public InvoiceDeliveryDTO find(@PathVariable UUID appointmentId,
                                   @RequestHeader(value = "X-User-Sub", defaultValue = "") String userSub) {
        return invoiceService.findDelivery(userSub.trim(), appointmentId);
    }
}
