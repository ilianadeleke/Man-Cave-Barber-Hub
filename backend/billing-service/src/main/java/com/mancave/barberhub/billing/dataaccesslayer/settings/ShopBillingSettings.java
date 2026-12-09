package com.mancave.barberhub.billing.dataaccesslayer.settings;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * The shop's billing information (BILL-07). There is only one row: {@link #SINGLETON_ID}.
 * The default commission split applies to barbers who have no rate of their own (UC-10).
 */
@Entity
@Table(name = "shop_billing_settings")
@Getter
@Setter
@NoArgsConstructor
public class ShopBillingSettings {

    public static final int SINGLETON_ID = 1;

    @Id
    private Integer id = SINGLETON_ID;

    private String businessName;
    private String email;
    private String phone;

    private String street;
    private String city;
    private String province;
    private String postalCode;

    private String gstNumber;
    private String qstNumber;

    @Column(precision = 6, scale = 3)
    private BigDecimal gstRate;

    @Column(precision = 6, scale = 3)
    private BigDecimal qstRate;

    @Column(precision = 5, scale = 2)
    private BigDecimal barberPercentage;

    @Column(precision = 5, scale = 2)
    private BigDecimal shopPercentage;

    private String invoicePrefix;
    private String invoiceNote;

    private Instant updatedAt;
    private String updatedBy;
}
