UPDATE users
SET is_active = TRUE,
    password_hash = '$2a$10$4jekTp/2d6AG9PqObALG9OuASeM1N9BnDmUvFqott.VQCgmWaVmUq'
WHERE username IN (
    'admin',
    'supervisor.it',
    'agent.it01',
    'agent.it02',
    'requester01',
    'requester02'
);

UPDATE support_team_members
SET is_active = TRUE
WHERE user_id IN (
    SELECT id
    FROM users
    WHERE username IN ('supervisor.it', 'agent.it01', 'agent.it02')
)
AND support_team_id = (
    SELECT id
    FROM support_teams
    WHERE code = 'IT-SUPPORT'
);
