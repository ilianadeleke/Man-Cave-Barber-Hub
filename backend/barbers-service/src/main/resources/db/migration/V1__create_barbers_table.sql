
CREATE TABLE barbers (
                         barber_id UUID PRIMARY KEY,

                         first_name VARCHAR(100) NOT NULL,
                         last_name VARCHAR(100) NOT NULL,

                         email VARCHAR(255) NOT NULL UNIQUE,
                         phone_number VARCHAR(30) NOT NULL,

                         barber_percentage DECIMAL(5, 2) NOT NULL,
                         shop_percentage DECIMAL(5, 2) NOT NULL,

                         barber_status VARCHAR(20) NOT NULL,

                         bio VARCHAR(2000),
                         profile_photo_url VARCHAR(2048),

                         CONSTRAINT valid_email_case
                             CHECK (email = LOWER(email)),

                         CONSTRAINT valid_barber_percentage
                             CHECK (barber_percentage BETWEEN 0 AND 100),

                         CONSTRAINT valid_shop_percentage
                             CHECK (shop_percentage BETWEEN 0 AND 100),

                         CONSTRAINT valid_commission_total
                             CHECK (barber_percentage + shop_percentage = 100),

                         CONSTRAINT valid_barber_status
                             CHECK (barber_status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TABLE barber_services (
                                 barber_id UUID NOT NULL,
                                 service_id UUID NOT NULL,

                                 PRIMARY KEY (barber_id, service_id),

                                 FOREIGN KEY (barber_id)
                                     REFERENCES barbers(barber_id)
);
