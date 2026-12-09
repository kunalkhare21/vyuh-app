ALTER TABLE workspaces
    ADD COLUMN subscription_tier VARCHAR(20) NOT NULL DEFAULT 'FREE';

CREATE TABLE platform_modules (
    module_key VARCHAR(80) NOT NULL,
    name VARCHAR(120) NOT NULL,
    category VARCHAR(80) NOT NULL,
    description VARCHAR(300) NOT NULL DEFAULT '',
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    free_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    paid_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INT NOT NULL DEFAULT 0,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (module_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE platform_settings (
    setting_key VARCHAR(80) NOT NULL,
    setting_value VARCHAR(500) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (setting_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO platform_modules
    (module_key, name, category, description, display_order)
VALUES
    ('projects', 'Projects', 'Work management', 'Create and manage workspace projects.', 10),
    ('tasks', 'Tasks and issues', 'Work management', 'Track issues, comments, and task activity.', 20),
    ('planning', 'Planning and sprints', 'Agile', 'Roadmaps, releases, sprint planning, and capacity.', 30),
    ('kanban', 'Kanban boards', 'Agile', 'Create boards and manage workflow columns.', 40),
    ('workflows', 'Workflows and approvals', 'Automation', 'Configure transitions, rules, and approvals.', 50),
    ('calendar', 'Calendar', 'Collaboration', 'Schedule and view workspace events.', 60),
    ('notifications', 'Notifications', 'Collaboration', 'Workspace alerts and notification preferences.', 70),
    ('games', 'Coffee Break games', 'Engagement', 'Chess, quick games, challenges, and scores.', 80);

INSERT INTO platform_settings (setting_key, setting_value)
VALUES
    ('allow_registration', 'true'),
    ('maintenance_mode', 'false');
