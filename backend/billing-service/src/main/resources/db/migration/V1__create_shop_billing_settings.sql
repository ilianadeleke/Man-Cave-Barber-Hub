-- MCBH-58 (BILL-07): the shop's billing information, printed on every invoice.
-- The shop has a single billing profile, so the table holds at most one row (id = 1).
CREATE TABLE shop_billing_settings (
    id                INTEGER        PRIMARY KEY,
    business_name     VARCHAR(100)   NOT NULL,
    email             VARCHAR(254)   NOT NULL,
    phone             VARCHAR(20)    NOT NULL,
    street            VARCHAR(150)   NOT NULL,
    city              VARCHAR(80)    NOT NULL,
    province          VARCHAR(2)     NOT NULL,
    postal_code       VARCHAR(7)     NOT NULL,
    gst_number        VARCHAR(15)    NOT NULL,
    qst_number        VARCHAR(16)    NOT NULL,
    gst_rate          NUMERIC(6, 3)  NOT NULL,
    qst_rate          NUMERIC(6, 3)  NOT NULL,
    barber_percentage NUMERIC(5, 2)  NOT NULL,
    shop_percentage   NUMERIC(5, 2)  NOT NULL,
    invoice_prefix    VARCHAR(10)    NOT NULL,
    invoice_note      VARCHAR(500),
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_by        VARCHAR(255),
    CONSTRAINT shop_billing_settings_single_row CHECK (id = 1),
    CONSTRAINT shop_billing_settings_rates CHECK (gst_rate BETWEEN 0 AND 100 AND qst_rate BETWEEN 0 AND 100),
    CONSTRAINT shop_billing_settings_split CHECK (
        barber_percentage BETWEEN 0 AND 100
        AND shop_percentage BETWEEN 0 AND 100
        AND barber_percentage + shop_percentage = 100)
);
