package com.allinedu.identity.infrastructure.security;

/** Nombres de los claims propios del token de AllinEdu. El "sub" es el correo. */
public final class JwtClaimNames {

    public static final String ISSUER = "allinedu";
    public static final String USER_ID = "uid";
    public static final String NAME = "name";
    public static final String ROLE = "role";
    public static final String ROLE_SCOPE = "role_scope";
    public static final String EDUCATION_LEVEL_ID = "education_level_id";
    public static final String SUPERVISOR_USER_ID = "supervisor_user_id";

    private JwtClaimNames() {
    }
}
