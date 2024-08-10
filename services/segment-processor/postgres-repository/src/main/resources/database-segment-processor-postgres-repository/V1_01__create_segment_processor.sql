CREATE TABLE grouping_key_segments
(
    cdc_tx_id           BIGINT,
    cdc_index           BIGINT,
    segment_id          UUID             NOT NULL,
    grouping_keys       TEXT             NOT NULL,
    entered_at          TIMESTAMP,
    exited_at           TIMESTAMP,
    metadata            JSONB            NOT NULL,
    payload             JSONB            NOT NULL,
    state               JSONB            NOT NULL,

    CONSTRAINT grouping_key_segments_pkey PRIMARY KEY (segment_id, grouping_keys)
);

CREATE INDEX ON grouping_key_segments (cdc_tx_id, cdc_index);
CREATE INDEX ON grouping_key_segments (segment_id);
