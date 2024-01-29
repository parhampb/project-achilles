CREATE TABLE grouping_key_segments
(
    segment_id          UUID             NOT NULL,
    grouping_keys       TEXT             NOT NULL,
    entered_at          TIMESTAMP,
    entered_at_tx_id    BIGINT,
    metadata            JSONB            NOT NULL,
    payload             JSONB            NOT NULL,
    state               JSONB            NOT NULL,

    CONSTRAINT grouping_key_segments_pkey PRIMARY KEY (segment_id, grouping_keys)
);

CREATE INDEX ON grouping_key_segments (entered_at, entered_at_tx_id);
