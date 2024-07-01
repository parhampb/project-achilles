CREATE TABLE contracts_list_rm
(
    position            BIGINT GENERATED ALWAYS AS IDENTITY,
    contract_id         UUID             NOT NULL PRIMARY KEY,
    name                VARCHAR(255)     NOT NULL,
    description         VARCHAR(2000)    NOT NULL,
    fields              JSONB            NOT NULL
);

CREATE INDEX contracts_list_rm_position ON contracts_list_rm (position);
CREATE INDEX contracts_list_rm_name_position ON contracts_list_rm (name, position);
