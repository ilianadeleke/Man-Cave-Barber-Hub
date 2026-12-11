-- MCBH-30: ISO weekday numbers (Monday = 1, Sunday = 7).
-- Opening times are local to the shop (America/Toronto), not UTC.
CREATE TABLE shop_hours (
    day_of_week INTEGER PRIMARY KEY CHECK (day_of_week BETWEEN 1 AND 7),
    open_time TIME,
    close_time TIME,
    closed BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT shop_hours_valid_times CHECK (
        (closed = TRUE AND open_time IS NULL AND close_time IS NULL)
        OR (closed = FALSE AND open_time IS NOT NULL AND close_time IS NOT NULL
            AND close_time > open_time)
    )
);

CREATE TABLE shop_closed_dates (
    closed_date DATE PRIMARY KEY,
    reason VARCHAR(255)
);

-- Provisional seed schedule for development; confirm with the client.
INSERT INTO shop_hours (day_of_week, open_time, close_time, closed) VALUES
    (1, TIME '09:00:00', TIME '19:00:00', FALSE),
    (2, TIME '09:00:00', TIME '19:00:00', FALSE),
    (3, TIME '09:00:00', TIME '19:00:00', FALSE),
    (4, TIME '09:00:00', TIME '19:00:00', FALSE),
    (5, TIME '09:00:00', TIME '19:00:00', FALSE),
    (6, TIME '09:00:00', TIME '17:00:00', FALSE),
    (7, NULL, NULL, TRUE);

-- Example closure for the initial development schedule.
INSERT INTO shop_closed_dates (closed_date, reason) VALUES (DATE '2026-12-25', NULL);
