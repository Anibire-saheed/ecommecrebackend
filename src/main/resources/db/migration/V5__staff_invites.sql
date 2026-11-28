-- Staff onboarding is now invite-link based: an admin creates one of these
-- with permission scopes attached up front, sends the link, and the
-- prospective staff member's account doesn't exist until they accept it.
CREATE TABLE staff_invites (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    token VARCHAR(100) NOT NULL UNIQUE,
    status ENUM('PENDING','ACCEPTED','EXPIRED','REVOKED') NOT NULL,
    invited_by_id BIGINT NOT NULL,
    created_user_id BIGINT,
    created_at DATETIME NOT NULL,
    expires_at DATETIME NOT NULL,
    accepted_at DATETIME,
    CONSTRAINT fk_invite_inviter FOREIGN KEY (invited_by_id) REFERENCES users(id),
    CONSTRAINT fk_invite_createduser FOREIGN KEY (created_user_id) REFERENCES users(id)
);

-- the scopes this invite grants the moment it's accepted
CREATE TABLE staff_invite_permissions (
    invite_id BIGINT NOT NULL,
    scope ENUM('ORDERS','SELLERS','PRODUCTS','USERS','PAYMENTS','REVIEWS') NOT NULL,
    CONSTRAINT fk_invitepermission_invite FOREIGN KEY (invite_id) REFERENCES staff_invites(id) ON DELETE CASCADE,
    PRIMARY KEY (invite_id, scope)
);
