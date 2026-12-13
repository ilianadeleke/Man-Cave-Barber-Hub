CREATE TABLE services (
                          service_id       UUID          PRIMARY KEY,
                          name             VARCHAR(80)   NOT NULL,
                          description      VARCHAR(255)  NOT NULL,
                          category         VARCHAR(20)   NOT NULL CHECK (category IN ('HAIRCUT','BEARD','SHAVE','COLOUR','KIDS','PACKAGE','OTHER')),
                          duration_minutes INTEGER       NOT NULL CHECK (duration_minutes > 0),
                          price            NUMERIC(8, 2) NOT NULL CHECK (price > 0),
                          is_active        BOOLEAN       NOT NULL DEFAULT TRUE
);