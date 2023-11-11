CREATE TABLE bookmarks
(
    process_name        VARCHAR          NOT NULL PRIMARY KEY,
    tx_id               BIGINT           NOT NULL,
    event_position      INT              NOT NULL
);
