CREATE TABLE segments_list_rm
(
    position                    BIGINT GENERATED ALWAYS AS IDENTITY,
    segment_id                  UUID             NOT NULL PRIMARY KEY,
    name                        VARCHAR(255)     NOT NULL,
    description                 VARCHAR(2000)    NOT NULL,
    grouping_keys               JSONB            NOT NULL,
    entry_constraint_fields     JSONB            NOT NULL,
    exit_constraint_fields      JSONB            NOT NULL
);

CREATE INDEX segments_list_rm_position ON segments_list_rm (position);
