CREATE TABLE IF NOT EXISTS gateway_route (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    route_id        TEXT    NOT NULL UNIQUE,
    name            TEXT,
    path_pattern    TEXT    NOT NULL,
    path_match_type TEXT    NOT NULL DEFAULT 'PREFIX',
    sort_order      INTEGER NOT NULL DEFAULT 0,
    protocol        TEXT    NOT NULL DEFAULT 'HTTP',
    strip_prefix    INTEGER NOT NULL DEFAULT 0,
    rewrite_path_from TEXT,
    rewrite_path_to   TEXT,
    load_balance_mode TEXT NOT NULL DEFAULT 'ROUND_ROBIN',
    session_sticky  INTEGER NOT NULL DEFAULT 0,
    enabled         INTEGER NOT NULL DEFAULT 1,
    auth_enabled    INTEGER NOT NULL DEFAULT 0,
    auth_type       TEXT,
    token_header    TEXT    DEFAULT 'Authorization',
    token_query_param TEXT,
    token_cookie    TEXT,
    upstream_auth_url TEXT,
    upstream_rpc_auth_service TEXT,
    login_url       TEXT,
    return_url_param TEXT   DEFAULT 'returnUrl',
    auth_exclude_paths TEXT,
    auth_host_whitelist TEXT,
    forward_header_names TEXT,
    custom_request_headers TEXT,
    ignore_ssl_verification INTEGER NOT NULL DEFAULT 0,
    token_revoke_auth_token TEXT,
    connect_timeout_ms INTEGER,
    read_timeout_ms INTEGER,
    send_timeout_ms INTEGER,
    max_client_body_bytes INTEGER,
    response_compression_enabled INTEGER NOT NULL DEFAULT 0,
    response_compression_min_bytes INTEGER,
    response_compression_content_types TEXT,
    created_at      TEXT,
    updated_at      TEXT
);

CREATE TABLE IF NOT EXISTS gateway_route_backend (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    route_id    INTEGER NOT NULL,
    uri         TEXT    NOT NULL,
    weight      INTEGER NOT NULL DEFAULT 1,
    enabled     INTEGER NOT NULL DEFAULT 1,
    sort_order  INTEGER NOT NULL DEFAULT 0,
    FOREIGN KEY (route_id) REFERENCES gateway_route(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS gateway_error_config (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    error_code  TEXT    NOT NULL,
    page_url    TEXT    NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_gateway_route_backend_route ON gateway_route_backend(route_id);

CREATE TABLE IF NOT EXISTS gateway_admin_user (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    username        TEXT    NOT NULL UNIQUE,
    password_hash   TEXT    NOT NULL,
    password_salt   TEXT    NOT NULL,
    enabled         INTEGER NOT NULL DEFAULT 1,
    created_at      TEXT,
    updated_at      TEXT
);

CREATE TABLE IF NOT EXISTS gateway_admin_session (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    token       TEXT    NOT NULL UNIQUE,
    user_id     INTEGER NOT NULL,
    client_ip   TEXT,
    expire_at   TEXT    NOT NULL,
    created_at  TEXT,
    FOREIGN KEY (user_id) REFERENCES gateway_admin_user(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_gateway_admin_session_user ON gateway_admin_session(user_id);
CREATE INDEX IF NOT EXISTS idx_gateway_admin_session_token ON gateway_admin_session(token);

CREATE TABLE IF NOT EXISTS gateway_system_settings (
    id                      INTEGER PRIMARY KEY CHECK (id = 1),
    client_ip_source_mode   TEXT    NOT NULL DEFAULT 'REMOTE',
    client_ip_header_names  TEXT    NOT NULL DEFAULT '[]',
    updated_at              TEXT
);

INSERT OR IGNORE INTO gateway_system_settings (id, client_ip_source_mode, client_ip_header_names, updated_at)
VALUES (1, 'REMOTE', '[]', datetime('now'));

CREATE TABLE IF NOT EXISTS gateway_admin_login_log (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    username    TEXT,
    success     INTEGER NOT NULL,
    reason      TEXT,
    client_ip   TEXT,
    created_at  TEXT    NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_gateway_admin_login_log_created ON gateway_admin_login_log(created_at);
