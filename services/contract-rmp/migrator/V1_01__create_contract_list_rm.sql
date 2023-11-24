CREATE TABLE contracts_list_rm
(
    contract_id         UUID             NOT NULL PRIMARY KEY,
    name                VARCHAR(255)     NOT NULL,
    description         VARCHAR(2000)    NOT NULL,
    fields              JSONB            NOT NULL
);
