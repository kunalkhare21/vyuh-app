CREATE TABLE app_info (
    id BIGINT NOT NULL PRIMARY KEY,
    app_name VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO app_info (id, app_name) VALUES (1, 'Heera');
