ALTER TABLE shop_billing_settings ALTER COLUMN email DROP NOT NULL;
ALTER TABLE shop_billing_settings ALTER COLUMN gst_number DROP NOT NULL;
ALTER TABLE shop_billing_settings ALTER COLUMN qst_number DROP NOT NULL;

INSERT INTO shop_billing_settings
    (id, business_name, phone, street, city, province, postal_code, gst_rate, qst_rate, invoice_prefix, updated_at)
SELECT 1, 'Man Cave Barber Studio', '+15146042040', '3678 Ch. de Chambly', 'Longueuil', 'QC', 'J4L 1N8',
       5.000, 9.975, 'INV-', CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM shop_billing_settings);
