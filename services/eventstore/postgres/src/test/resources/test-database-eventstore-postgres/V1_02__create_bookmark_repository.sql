CREATE TABLE alt_bookmarks
(
    process_name        VARCHAR          NOT NULL PRIMARY KEY,
    tx_id               BIGINT           NOT NULL,
    version             INT              NOT NULL
);
