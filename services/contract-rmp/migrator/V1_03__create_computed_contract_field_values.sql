CREATE TABLE computed_contract_field_values
(
    cdc_tx_id                       BIGINT NOT NULL,
    cdc_index                       BIGINT NOT NULL,
    changed_at                      TIMESTAMP NOT NULL,
    computed_contract_field_id      UUID NOT NULL,
    contract_id                     UUID NOT NULL,
    contract_field_name             TEXT NOT NULL,
    contract_field_type             TEXT NOT NULL,
    priority                        INT NOT NULL,
    field_value                     TEXT NOT NULL
);

CREATE INDEX ON computed_contract_field_values (cdc_tx_id, cdc_index);
CREATE INDEX ON computed_contract_field_values (computed_contract_field_id, cdc_tx_id, cdc_index);
