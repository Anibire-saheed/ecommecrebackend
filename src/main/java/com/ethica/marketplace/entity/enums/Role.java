package com.ethica.marketplace.entity.enums;

public enum Role {
    BUYER, SELLER, ADMIN,
    // Created only by an ADMIN (never self-registered) — a staff account that
    // can be granted read-only "monitor" access to specific areas of the site
    // via AdminPermission, without full ADMIN privileges.
    STAFF
}
