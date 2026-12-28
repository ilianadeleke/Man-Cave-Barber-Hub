package com.mancave.barberhub.billing.dataaccesslayer.invoices;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "invoices")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Invoice {

    @Id
    private UUID invoiceId;

    private String invoiceNumber;
    private UUID appointmentId;

    private String customerSub;
    private String customerName;
    private String customerEmail;
    private String language;

    private LocalDate appointmentDate;
    private LocalTime startTime;
    private int durationMinutes;
    private String barberName;
    private String serviceName;

    @Column(precision = 10, scale = 2)
    private BigDecimal price;

    @Column(precision = 6, scale = 3)
    private BigDecimal gstRate;

    @Column(precision = 6, scale = 3)
    private BigDecimal qstRate;

    @Column(precision = 10, scale = 2)
    private BigDecimal gstAmount;

    @Column(precision = 10, scale = 2)
    private BigDecimal qstAmount;

    @Column(precision = 10, scale = 2)
    private BigDecimal total;

    private String shopName;
    private String shopEmail;
    private String shopPhone;
    private String shopAddress;
    private String gstNumber;
    private String qstNumber;
    private String note;

    @Enumerated(EnumType.STRING)
    private EmailStatus emailStatus;

    private Instant emailSentAt;
    private Instant createdAt;

    public void markEmailSent(Instant sentAt) {
        emailStatus = EmailStatus.SENT;
        emailSentAt = sentAt;
    }

    public void markEmailResent(String recipient, Instant sentAt) {
        customerEmail = recipient;
        markEmailSent(sentAt);
    }

    public void markEmailFailed() {
        emailStatus = EmailStatus.FAILED;
    }
}
