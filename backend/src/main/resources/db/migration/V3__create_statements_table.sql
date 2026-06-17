-- V3: Tabela de extratos importados
CREATE TABLE statements (
    id           UUID         NOT NULL DEFAULT gen_random_uuid(),
    user_id      UUID         NOT NULL,
    bank_name    VARCHAR(100) NOT NULL,
    period_start DATE,
    period_end   DATE,
    file_name    VARCHAR(255) NOT NULL,
    status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at   TIMESTAMP    NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_statements PRIMARY KEY (id),
    CONSTRAINT fk_statements_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_statements_status CHECK (status IN ('PENDING', 'PROCESSING', 'CATEGORIZED', 'INSIGHTS_READY'))
);

CREATE INDEX idx_statements_user_id ON statements (user_id);
CREATE INDEX idx_statements_status ON statements (status);
