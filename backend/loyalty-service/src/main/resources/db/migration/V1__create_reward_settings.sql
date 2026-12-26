
-- The shop has one earning rule, so the table holds at most one row (id = 1).
-- Points already earned are stored with each visit (REWARD-01), so changing this rule only affects new visits.
CREATE TABLE earning_rule (
                              id          INTEGER      PRIMARY KEY,
                              method      VARCHAR(10)  NOT NULL,
                              points      INTEGER      NOT NULL,
                              updated_at  TIMESTAMP WITH TIME ZONE NOT NULL,
                              updated_by  VARCHAR(255),
                              CONSTRAINT earning_rule_single_row CHECK (id = 1),
                              CONSTRAINT earning_rule_method CHECK (method IN ('VISIT', 'DOLLAR')),
                              CONSTRAINT earning_rule_points CHECK (points BETWEEN 1 AND 1000)
);

-- Default until the admin changes it: 10 points per visit.
INSERT INTO earning_rule (id, method, points, updated_at, updated_by)
VALUES (1, 'VISIT', 10, CURRENT_TIMESTAMP, NULL);

CREATE TABLE rewards (
                         reward_id    UUID          PRIMARY KEY,
                         name         VARCHAR(80)   NOT NULL,
                         description  VARCHAR(255),
                         points_cost  INTEGER       NOT NULL CHECK (points_cost BETWEEN 1 AND 100000),
                         is_active    BOOLEAN       NOT NULL DEFAULT TRUE,
                         created_at   TIMESTAMP WITH TIME ZONE NOT NULL,
                         updated_at   TIMESTAMP WITH TIME ZONE NOT NULL
);
