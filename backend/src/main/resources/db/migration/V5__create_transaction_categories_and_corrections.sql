-- V5: Tabela de categorização + tabela de correções do usuário

-- Classificação final de cada transação (1:1 com transactions)
CREATE TABLE transaction_categories (
    id               UUID           NOT NULL DEFAULT gen_random_uuid(),
    transaction_id   UUID           NOT NULL,
    category_id      UUID           NOT NULL,
    confidence_score NUMERIC(5, 4),
    source           VARCHAR(20)    NOT NULL,
    created_at       TIMESTAMP      NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_transaction_categories PRIMARY KEY (id),
    CONSTRAINT uq_transaction_categories_transaction UNIQUE (transaction_id),
    CONSTRAINT fk_tc_transaction FOREIGN KEY (transaction_id) REFERENCES transactions (id) ON DELETE CASCADE,
    CONSTRAINT fk_tc_category FOREIGN KEY (category_id) REFERENCES categories (id),
    CONSTRAINT chk_tc_source CHECK (source IN ('AI', 'AI_CACHED', 'LEARNED', 'USER_CORRECTION'))
);

CREATE INDEX idx_tc_transaction_id ON transaction_categories (transaction_id);
CREATE INDEX idx_tc_category_id ON transaction_categories (category_id);

-- Log de correções do usuário (base do sistema de aprendizado)
CREATE TABLE user_corrections (
    id                              UUID         NOT NULL DEFAULT gen_random_uuid(),
    user_id                         UUID         NOT NULL,
    transaction_description_pattern VARCHAR(500) NOT NULL,
    old_category_id                 UUID,
    new_category_id                 UUID         NOT NULL,
    created_at                      TIMESTAMP    NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_user_corrections PRIMARY KEY (id),
    CONSTRAINT fk_uc_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_uc_old_category FOREIGN KEY (old_category_id) REFERENCES categories (id),
    CONSTRAINT fk_uc_new_category FOREIGN KEY (new_category_id) REFERENCES categories (id)
);

CREATE INDEX idx_uc_user_id ON user_corrections (user_id);
-- Índice para lookup rápido no Chain of Responsibility (LEARNED)
CREATE INDEX idx_uc_user_pattern ON user_corrections (user_id, transaction_description_pattern);
