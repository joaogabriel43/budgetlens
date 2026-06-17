-- V6: Tabela de insights gerados por IA
CREATE TABLE insights (
    id           UUID      NOT NULL DEFAULT gen_random_uuid(),
    statement_id UUID      NOT NULL,
    type         VARCHAR(50) NOT NULL,
    content      TEXT      NOT NULL,
    period       VARCHAR(50),
    created_at   TIMESTAMP NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_insights PRIMARY KEY (id),
    CONSTRAINT fk_insights_statement FOREIGN KEY (statement_id) REFERENCES statements (id) ON DELETE CASCADE
);

CREATE INDEX idx_insights_statement_id ON insights (statement_id);
CREATE INDEX idx_insights_type ON insights (type);
