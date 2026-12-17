package cl.asti.agroalerta.model;

import java.util.Set;

public final class Roles {
    private Roles() {}

    public static final String ADMIN = "ADMIN";
    public static final String SUPERVISOR = "SUPERVISOR";
    public static final String MAINTENANCE = "MAINTENANCE";
    public static final String MANAGEMENT = "MANAGEMENT";
    public static final String ASTI = "ASTI";

    public static final Set<String> TODOS = Set.of(ADMIN, SUPERVISOR, MAINTENANCE, MANAGEMENT, ASTI);
}
