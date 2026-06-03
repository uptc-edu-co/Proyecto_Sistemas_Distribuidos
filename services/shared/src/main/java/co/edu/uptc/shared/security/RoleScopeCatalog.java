package co.edu.uptc.shared.security;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class RoleScopeCatalog {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_OFFICER = "OFFICER";
    public static final String ROLE_AUDITOR = "AUDITOR";
    public static final String ROLE_USER = "USER";

    public static final String CREATE_CONTRACT = "create:contract";
    public static final String UPDATE_CONTRACT = "update:contracts";
    public static final String VIEW_CONTRACTS = "view:contracts";
    public static final String VIEW_CONTRACTS_BY_ID = "view:contracts:by_id";
    public static final String CREATE_SUPPLIER = "create:supplier";
    public static final String UPDATE_SUPPLIER = "update:supplier";
    public static final String VIEW_SUPPLIERS = "view:suppliers";
    public static final String VIEW_AUDIT = "view:audit";
    public static final String ADMIN_ROLES = "admin:roles";

    private static final Map<String, Set<String>> ROLE_SCOPES = Map.of(
            ROLE_ADMIN, Set.of(
                    CREATE_CONTRACT,
                    UPDATE_CONTRACT,
                    VIEW_CONTRACTS,
                    VIEW_CONTRACTS_BY_ID,
                    CREATE_SUPPLIER,
                    UPDATE_SUPPLIER,
                    VIEW_SUPPLIERS,
                        VIEW_AUDIT,
                        ADMIN_ROLES
            ),
            ROLE_OFFICER, Set.of(
                    CREATE_CONTRACT,
                    UPDATE_CONTRACT,
                    CREATE_SUPPLIER,
                    VIEW_CONTRACTS,
                    VIEW_CONTRACTS_BY_ID,
                    VIEW_SUPPLIERS
            ),
            ROLE_AUDITOR, Set.of(
                    VIEW_CONTRACTS,
                    VIEW_CONTRACTS_BY_ID,
                    VIEW_AUDIT
            ),
            ROLE_USER, Set.of()
    );

    private RoleScopeCatalog() {
    }

    public static Set<String> scopesForRole(String roleName) {
        if (roleName == null) {
            return Set.of();
        }

        return ROLE_SCOPES.getOrDefault(roleName.trim().toUpperCase(), Set.of());
    }

    public static Set<String> allScopes() {
        Set<String> scopes = new LinkedHashSet<>();
        ROLE_SCOPES.values().forEach(scopes::addAll);
        return Set.copyOf(scopes);
    }

    /**
     * Infiere el nombre del rol a partir de la lista de scopes (header X-Scopes).
     * Orden de precedencia: ADMIN > AUDITOR > OFFICER > USER.
     */
    public static String inferRoleFromScopes(Collection<String> scopes) {
        if (scopes == null || scopes.isEmpty()) return ROLE_USER;
        Set<String> s = scopes instanceof Set ? (Set<String>) scopes : Set.copyOf(scopes);

        if (s.contains(ADMIN_ROLES)) return ROLE_ADMIN;
        if (s.contains(VIEW_AUDIT) && !s.contains(CREATE_SUPPLIER) && !s.contains(CREATE_CONTRACT)) return ROLE_AUDITOR;
        if (s.contains(CREATE_SUPPLIER) || s.contains(CREATE_CONTRACT)) return ROLE_OFFICER;
        return ROLE_USER;
    }

    /**
     * Versión que acepta el header crudo separado por comas.
     */
    public static String inferRoleFromScopesHeader(String scopesHeader) {
        if (scopesHeader == null || scopesHeader.isBlank()) return ROLE_USER;
        Set<String> scopes = Arrays.stream(scopesHeader.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
        return inferRoleFromScopes(scopes);
    }
}