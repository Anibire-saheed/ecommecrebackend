package com.ethica.marketplace.entity.enums;

// Each value corresponds to a read-only "monitor" endpoint area under /api/staff/**.
// An admin grants one or more of these to a STAFF user via AdminPermission.
public enum PermissionScope {
    ORDERS, SELLERS, PRODUCTS, USERS, PAYMENTS, REVIEWS
}
