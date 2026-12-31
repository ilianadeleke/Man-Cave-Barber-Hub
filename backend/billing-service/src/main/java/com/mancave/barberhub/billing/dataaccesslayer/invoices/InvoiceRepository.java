package com.mancave.barberhub.billing.dataaccesslayer.invoices;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID>, JpaSpecificationExecutor<Invoice> {

    Optional<Invoice> findByAppointmentId(UUID appointmentId);

    Optional<Invoice> findByAppointmentIdAndCustomerSub(UUID appointmentId, String customerSub);

    @Query(value = "SELECT nextval('billing.invoice_number_seq')", nativeQuery = true)
    long nextNumber();
}
