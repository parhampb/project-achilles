CREATE TABLE data_ingest_events
(
    tx_id               BIGINT           NOT NULL,
    event_position      INT2             NOT NULL,
    inserted_at         TIMESTAMP        NOT NULL,
    contract_id         UUID             NOT NULL,
    payload             JSONB            NOT NULL,
    metadata            JSONB            NOT NULL,
    payload_hash        CHAR(32)         NOT NULL,
    PRIMARY KEY (contract_id, payload_hash)
);

CREATE INDEX tx_id_event_position ON data_ingest_events(tx_id, event_position);
