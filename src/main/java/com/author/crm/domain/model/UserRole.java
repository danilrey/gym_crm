package com.author.crm.domain.model;

public enum UserRole {
    TRAINEE("TRAINEE", "ROLE_TRAINEE"),
    TRAINER("TRAINER", "ROLE_TRAINER");

    private final String roleName;
    private final String authority;

    UserRole(String roleName, String authority) {
        this.roleName = roleName;
        this.authority = authority;
    }

    public String getRoleName() {
        return roleName;
    }

    public String getAuthority() {
        return authority;
    }
}
