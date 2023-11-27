CREATE TABLE segments_list_rm
(
    segment_id          UUID             NOT NULL PRIMARY KEY,
    name                VARCHAR(255)     NOT NULL,
    description         VARCHAR(2000)    NOT NULL,
    grouping_keys       JSONB            NOT NULL,
    constraint_fields   JSONB            NOT NULL
);
