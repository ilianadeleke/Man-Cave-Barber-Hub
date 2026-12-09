CREATE TABLE customers (
    customer_id        UUID         PRIMARY KEY,
    first_name         VARCHAR(80)  NOT NULL,
    last_name          VARCHAR(80)  NOT NULL,
    phone_number       VARCHAR(20)  NOT NULL UNIQUE,
    preferred_language VARCHAR(2)   NOT NULL DEFAULT 'EN' CHECK (preferred_language IN ('EN','FR')),
    registered_on      DATE         NOT NULL
);

CREATE TABLE user_accounts (
    user_id           UUID         PRIMARY KEY,
    auth0_user_id     VARCHAR(128) NOT NULL UNIQUE,
    email             VARCHAR(254) NOT NULL UNIQUE,
    role              VARCHAR(10)  NOT NULL CHECK (role IN ('CUSTOMER','BARBER','ADMIN')),
    linked_profile_id UUID,
    is_active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT chk_profile_link CHECK (role = 'ADMIN' OR linked_profile_id IS NOT NULL)
);