CREATE TABLE mapped_contract_computed_field_rm
(
    position                    BIGINT GENERATED ALWAYS AS IDENTITY,
    contract_id                 UUID            NOT NULL,
    contract_field_name         TEXT            NOT NULL,
    contract_field_type         TEXT            NOT NULL,
    computed_contract_field_id  UUID            NOT NULL,
    priority                    INT             NOT NULL,
    CONSTRAINT mapped_contract_computed_field_rm_pkey PRIMARY KEY (contract_id, contract_field_name, computed_contract_field_id)
);

CREATE INDEX mapped_contract_computed_field_rm_position ON mapped_contract_computed_field_rm (position);
CREATE INDEX mapped_contract_computed_field_rm_contract ON mapped_contract_computed_field_rm (contract_id, priority);
