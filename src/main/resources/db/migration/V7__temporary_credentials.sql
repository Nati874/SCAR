ALTER TABLE account_credentials ADD must_change_password BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE account_credentials ADD credential_version BIGINT DEFAULT 0 NOT NULL;
