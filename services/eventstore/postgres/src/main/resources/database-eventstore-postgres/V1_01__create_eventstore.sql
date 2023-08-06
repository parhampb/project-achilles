CREATE TABLE events
(
    tx_id               BIGINT           NOT NULL,
    stream_type         TEXT             NOT NULL,
    stream_id           TEXT             NOT NULL,
    version             INT              NOT NULL,
    event_type          TEXT             NOT NULL,
    metadata            JSON             NOT NULL,
    payload             JSON             NOT NULL,
    PRIMARY KEY (stream_type, stream_id, version)
);

CREATE UNIQUE INDEX tx_id_version ON events(tx_id, version)
