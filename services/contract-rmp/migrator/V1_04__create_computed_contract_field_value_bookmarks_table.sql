CREATE TABLE computed_contract_field_values_bookmarks
(
    process_name        TEXT             PRIMARY KEY NOT NULL,
    cdc_tx_id           BIGINT           NOT NULL,
    cdc_index           INT              NOT NULL
);
