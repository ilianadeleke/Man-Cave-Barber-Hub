INSERT INTO barbers (barber_id, first_name, last_name, email, phone_number, barber_percentage, shop_percentage, barber_status, bio, profile_photo_url) VALUES
                                                                                                                                                           ('ba000000-0000-4000-8000-000000000001', 'Marcus', 'Bell', 'marcus.dev@example.com', '514-555-0101', 60, 40, 'ACTIVE', 'Fades and sharp line-ups. 10 years behind the chair.', NULL),
                                                                                                                                                           ('ba000000-0000-4000-8000-000000000002', 'Sofia', 'Reyes', 'sofia.dev@example.com', '514-555-0102', 60, 40, 'ACTIVE', 'Scissor cuts and longer styles.', NULL),
                                                                                                                                                           ('ba000000-0000-4000-8000-000000000003', 'Jay', 'Tremblay', 'jay.dev@example.com', '514-555-0103', 55, 45, 'ACTIVE', 'Beard specialist, hot towel included.', NULL),
                                                                                                                                                           ('ba000000-0000-4000-8000-000000000004', 'Old', 'Timer', 'old.dev@example.com', '514-555-0104', 50, 50, 'INACTIVE', 'Left the shop: must NOT appear on the site.', NULL)
    ON CONFLICT (barber_id) DO NOTHING;

INSERT INTO barber_services (barber_id, service_id) VALUES
                                                        ('ba000000-0000-4000-8000-000000000001', '5e000000-0000-4000-8000-000000000001'),
                                                        ('ba000000-0000-4000-8000-000000000001', '5e000000-0000-4000-8000-000000000002'),
                                                        ('ba000000-0000-4000-8000-000000000002', '5e000000-0000-4000-8000-000000000001'),
                                                        ('ba000000-0000-4000-8000-000000000002', '5e000000-0000-4000-8000-000000000004'),
                                                        ('ba000000-0000-4000-8000-000000000003', '5e000000-0000-4000-8000-000000000003'),
                                                        ('ba000000-0000-4000-8000-000000000004', '5e000000-0000-4000-8000-000000000001')
    ON CONFLICT DO NOTHING;