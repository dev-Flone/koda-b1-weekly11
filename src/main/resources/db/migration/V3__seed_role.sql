
-- =========================================================
-- V3: Seed mandatory application roles
-- =========================================================

INSERT INTO roles (code, name, description)
VALUES
    (
        'REQUESTER',
        'Requester',
        'User who creates and tracks support tickets'
    ),
    (
        'AGENT',
        'Agent',
        'Support staff who handles assigned tickets'
    ),
    (
        'SUPERVISOR',
        'Supervisor',
        'Support team supervisor who manages ticket assignments'
    ),
    (
        'ADMIN',
        'Administrator',
        'System administrator with administrative privileges'
    );
