CREATE TABLE grouping_key_segments
(
    tx_id               BIGINT           NOT NULL,
    segment_id          UUID             NOT NULL,
    grouping_keys       TEXT             NOT NULL,
    entered_at          TIMESTAMP,
    is_complete         BOOLEAN          NOT NULL,
    metadata            JSONB            NOT NULL,
    payload             JSONB            NOT NULL,
    PRIMARY KEY (segment_id, grouping_keys)
);
