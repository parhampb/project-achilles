CREATE TABLE grouping_key_segments
(
    segment_id          UUID             NOT NULL,
    grouping_keys       TEXT             NOT NULL,
    entered_at          TIMESTAMP,
    entered_at_tx_id    BIGINT,
    is_complete         BOOLEAN          NOT NULL,
    metadata            JSONB            NOT NULL,
    payload             JSONB            NOT NULL,

    CONSTRAINT grouping_key_segments_pkey PRIMARY KEY (segment_id, grouping_keys)
);
