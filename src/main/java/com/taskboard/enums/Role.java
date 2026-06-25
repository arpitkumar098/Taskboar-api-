package com.taskboard.enums;

/**
 * Workspace member roles — enforced at the database level.
 * PostgreSQL stores this as a VARCHAR with CHECK constraint (via Hibernate).
 */
public enum Role {
    ADMIN,
    MEMBER,
    VIEWER
}
