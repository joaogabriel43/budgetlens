-- V4: Tabela de transações brutas parseadas
CREATE TABLE transactions (
    id               UUID           NOT NULL DEFAULT gen_random_uuid(),
    statement_id     UUID           NOT NULL,
    date             DATE           NOT NULL,
    description      VARCHAR(500)   NOT NULL,
    amount           NUMERIC(15, 2) NOT NULL,
    transaction_type VARCHAR(10)    NOT NULL,
    raw_text         TEXT,

    CONSTRAINT pk_transactions PRIMARY KEY (id),
    CONSTRAINT fk_transactions_statement FOREIGN KEY (statement_id) REFERENCES statements (id) ON DELETE CASCADE,
    CONSTRAINT chk_transactions_type CHECK (transaction_type IN ('DEBIT', 'CREDIT'))
);

CREATE INDEX idx_transactions_statement_id ON transactions (statement_id);
CREATE INDEX idx_transactions_date ON transactions (date);
CREATE INDEX idx_transactions_description ON transactions (description);
