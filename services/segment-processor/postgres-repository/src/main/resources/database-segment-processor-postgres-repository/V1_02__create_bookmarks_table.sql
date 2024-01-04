CREATE TABLE bookmarks
(
    process_name        TEXT             PRIMARY KEY NOT NULL,
    entered_at          TIMESTAMP        NOT NULL,
    entered_at_tx_id    BIGINT           NOT NULL
);
