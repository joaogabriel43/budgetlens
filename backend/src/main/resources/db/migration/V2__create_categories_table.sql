-- V2: Tabela de categorias + seed das categorias do sistema
CREATE TABLE categories (
    id        UUID         NOT NULL DEFAULT gen_random_uuid(),
    name      VARCHAR(100) NOT NULL,
    icon      VARCHAR(50),
    color     VARCHAR(20),
    is_system BOOLEAN      NOT NULL DEFAULT FALSE,
    user_id   UUID,                  -- NULL para categorias do sistema

    CONSTRAINT pk_categories PRIMARY KEY (id),
    CONSTRAINT fk_categories_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_categories_user_id ON categories (user_id);
CREATE INDEX idx_categories_is_system ON categories (is_system);

-- Categorias do sistema (imutáveis, não pertencem a nenhum usuário)
INSERT INTO categories (id, name, icon, color, is_system, user_id) VALUES
    (gen_random_uuid(), 'Alimentação',  'restaurant',     '#FF6B6B', TRUE, NULL),
    (gen_random_uuid(), 'Transporte',   'directions_car', '#4ECDC4', TRUE, NULL),
    (gen_random_uuid(), 'Saúde',        'favorite',       '#45B7D1', TRUE, NULL),
    (gen_random_uuid(), 'Lazer',        'sports_esports', '#96CEB4', TRUE, NULL),
    (gen_random_uuid(), 'Educação',     'school',         '#FFEAA7', TRUE, NULL),
    (gen_random_uuid(), 'Moradia',      'home',           '#DDA0DD', TRUE, NULL),
    (gen_random_uuid(), 'Salário',      'payments',       '#98FB98', TRUE, NULL),
    (gen_random_uuid(), 'Outros',       'category',       '#B0BEC5', TRUE, NULL);
