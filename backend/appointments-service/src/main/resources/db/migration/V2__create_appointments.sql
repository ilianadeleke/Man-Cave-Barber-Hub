-- CUST-04a: appointments keep a copy of the service and barber as they were when booked,
-- so later price or name changes don't change existing appointments.
CREATE TABLE appointments (
    appointment_id   UUID PRIMARY KEY,
    customer_sub     VARCHAR(128)             NOT NULL,
    barber_id        UUID                     NOT NULL,
    barber_name      VARCHAR(101)             NOT NULL,
    service_id       UUID                     NOT NULL,
    service_name     VARCHAR(100)             NOT NULL,
    price            NUMERIC(10, 2)           NOT NULL CHECK (price >= 0),
    duration_minutes INTEGER                  NOT NULL CHECK (duration_minutes > 0),
    appointment_date DATE                     NOT NULL,
    start_time       TIME                     NOT NULL,
    end_time         TIME                     NOT NULL,
    status           VARCHAR(20)              NOT NULL,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT chk_appointments_times CHECK (start_time < end_time)
);

CREATE INDEX idx_appointments_barber_date ON appointments (barber_id, appointment_date);
CREATE INDEX idx_appointments_customer ON appointments (customer_sub, appointment_date);
