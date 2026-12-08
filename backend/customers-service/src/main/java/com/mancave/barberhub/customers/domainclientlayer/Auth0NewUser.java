package com.mancave.barberhub.customers.domainclientlayer;

import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;

/**
 * A user to create in the Auth0 database connection (email + password signup).
 * {@link #toString()} hides the password so it can't end up in logs.
 */
public record Auth0NewUser(String email, String password, String firstName, String lastName, LanguageEnum language) {

    @Override
    public String toString() {
        return "Auth0NewUser[email=" + email + ", password=***, firstName=" + firstName
                + ", lastName=" + lastName + ", language=" + language + "]";
    }
}
