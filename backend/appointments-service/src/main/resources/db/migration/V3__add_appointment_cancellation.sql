-- CUST-06: a cancelled appointment stays in the customer's history, so we keep the row and note when.
ALTER TABLE appointments ADD COLUMN cancelled_at TIMESTAMP WITH TIME ZONE;

-- Only the statuses the app knows. Add the new ones here when completed and no-show come.
ALTER TABLE appointments ADD CONSTRAINT chk_appointments_status CHECK (status IN ('BOOKED', 'CANCELLED'));

-- CUST-06: the shop's policies, set by the admin in Settings. One row only (id = 1).
CREATE TABLE shop_policies (
                               id                        INTEGER                  PRIMARY KEY CHECK (id = 1),
                               cancellation_notice_hours INTEGER                  NOT NULL CHECK (cancellation_notice_hours BETWEEN 0 AND 168),
                               updated_at                TIMESTAMP WITH TIME ZONE NOT NULL
);

INSERT INTO shop_policies (id, cancellation_notice_hours, updated_at) VALUES (1, 24, CURRENT_TIMESTAMP);
