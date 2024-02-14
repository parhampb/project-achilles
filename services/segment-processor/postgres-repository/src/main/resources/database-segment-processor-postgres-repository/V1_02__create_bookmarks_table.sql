CREATE TABLE bookmarks
(
    process_name        TEXT             PRIMARY KEY NOT NULL,
    cdc_tx_id           BIGINT           NOT NULL,
    cdc_index           INT              NOT NULL
);
