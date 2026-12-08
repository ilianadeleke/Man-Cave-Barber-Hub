package com.mancave.barberhub.customers.dataaccesslayer;

/**
 * Roles of the Identity &amp; Access sub-domain.
 * The names must match the Auth0 role names exactly, because the gateway reads them
 * from the https://mancave-barberhub/roles claim.
 */
public enum UserRoleEnum {
    CUSTOMER,
    BARBER,
    ADMIN
}
