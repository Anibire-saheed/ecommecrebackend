-- Add STAFF as a valid role (created only by an ADMIN, never self-registered)
ALTER TABLE users MODIFY COLUMN role ENUM('BUYER','SELLER','ADMIN','STAFF') NOT NULL;

-- Tracks whether a buyer has completed onboarding (verified email + at least
-- one verified address)
ALTER TABLE users ADD COLUMN onboarding_completed BOOLEAN NOT NULL DEFAULT FALSE;

-- Grants a STAFF (or ADMIN) user read-only "monitor" access to one area of
-- the site — ORDERS, SELLERS, PRODUCTS, USERS, PAYMENTS, or REVIEWS
CREATE TABLE admin_permissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    scope ENUM('ORDERS','SELLERS','PRODUCTS','USERS','PAYMENTS','REVIEWS') NOT NULL,
    granted_by_id BIGINT NOT NULL,
    granted_at DATETIME NOT NULL,
    CONSTRAINT fk_permission_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_permission_granter FOREIGN KEY (granted_by_id) REFERENCES users(id),
    CONSTRAINT uq_user_scope UNIQUE (user_id, scope)
);
