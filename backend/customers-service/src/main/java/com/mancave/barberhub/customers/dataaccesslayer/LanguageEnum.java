package com.mancave.barberhub.customers.dataaccesslayer;

/**
 * Languages supported by the app (MCBH-14). English is the default for new users.
 */
public enum LanguageEnum {
    EN,
    FR;

    public static final LanguageEnum DEFAULT = EN;
}
