CREATE TABLE contract_computed_fields_list_rm
(
    position                    BIGINT GENERATED ALWAYS AS IDENTITY,
    contract_computed_field_id  UUID             NOT NULL PRIMARY KEY,
    name                        VARCHAR(255)     NOT NULL,
    description                 VARCHAR(2000)    NOT NULL,
    mapped_contract_fields      JSONB            NOT NULL
);

CREATE INDEX contract_computed_fields_list_rm_position ON contract_computed_fields_list_rm (position);
CREATE INDEX contract_computed_fields_list_rm_name_position ON contract_computed_fields_list_rm (name, position);
