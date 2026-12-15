INSERT INTO services (service_id, name, description, category, duration_minutes, price, is_active) VALUES
                                                                                                       ('5e000000-0000-4000-8000-000000000001', 'Classic haircut', 'Scissor or clipper cut, styled.', 'HAIRCUT', 30, 30.00, TRUE),
                                                                                                       ('5e000000-0000-4000-8000-000000000002', 'Skin fade', 'Fade down to the skin.', 'HAIRCUT', 45, 38.00, TRUE),
                                                                                                       ('5e000000-0000-4000-8000-000000000003', 'Beard trim', 'Shape and line-up.', 'BEARD', 20, 20.00, TRUE),
                                                                                                       ('5e000000-0000-4000-8000-000000000004', 'Kids cut', 'Under 12.', 'KIDS', 30, 22.00, TRUE)
    ON CONFLICT (service_id) DO NOTHING;