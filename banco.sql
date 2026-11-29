-- =====================================================================
-- Banco de Alimentos - estrutura e dados de exemplo (PostgreSQL)
-- Rode este script inteiro no SQL Editor do Neon (ou no psql local).
-- =====================================================================

DROP TABLE IF EXISTS item;
DROP TABLE IF EXISTS doacao;

-- Uma doacao recebida pela ONG (cabecalho)
CREATE TABLE doacao (
    id               SERIAL       PRIMARY KEY,
    doador           VARCHAR(100) NOT NULL,
    data_recebimento DATE         NOT NULL
);

-- Cada item pertence a uma doacao (chave estrangeira item.doacao_id).
-- ON DELETE CASCADE: excluir a doacao exclui os itens dela (composicao).
CREATE TABLE item (
    id          SERIAL      PRIMARY KEY,
    doacao_id   INT         NOT NULL REFERENCES doacao (id) ON DELETE CASCADE,
    tipo        VARCHAR(20) NOT NULL CHECK (tipo IN ('PERECIVEL', 'NAO_PERECIVEL', 'HIGIENE')),
    descricao   VARCHAR(60) NOT NULL,
    quantidade  INT         NOT NULL CHECK (quantidade > 0),
    validade    DATE,
    refrigerado BOOLEAN     NOT NULL DEFAULT FALSE
);

-- Regra garantida pelo banco: o mesmo produto nao se repete na mesma doacao
-- (ignorando maiusculas/minusculas). E esta regra que demonstra o ROLLBACK:
-- se o 2o item repetir o 1o, o INSERT falha e a doacao inteira e desfeita.
CREATE UNIQUE INDEX uq_item_doacao_descricao ON item (doacao_id, LOWER(descricao));

-- ---------------------------------------------------------------------
-- Dados de exemplo. As datas sao relativas a CURRENT_DATE para que a
-- fila de distribuicao sempre tenha itens urgentes no dia da apresentacao.
-- ---------------------------------------------------------------------
INSERT INTO doacao (doador, data_recebimento) VALUES
    ('Supermercado Bom Preco', CURRENT_DATE - 5),
    ('Padaria Pao Quente',     CURRENT_DATE - 1),
    ('Maria Silva',            CURRENT_DATE - 10);

INSERT INTO item (doacao_id, tipo, descricao, quantidade, validade, refrigerado) VALUES
    (1, 'PERECIVEL',     'Iogurte natural',    24, CURRENT_DATE + 2,   TRUE),
    (1, 'NAO_PERECIVEL', 'Arroz 5kg',          10, CURRENT_DATE + 300, FALSE),
    (1, 'NAO_PERECIVEL', 'Feijao 1kg',         15, CURRENT_DATE + 180, FALSE),
    (2, 'PERECIVEL',     'Pao frances',        40, CURRENT_DATE + 1,   FALSE),
    (2, 'PERECIVEL',     'Bolo de fuba',        6, CURRENT_DATE + 4,   FALSE),
    (3, 'HIGIENE',       'Sabonete',           30, NULL,               FALSE),
    (3, 'NAO_PERECIVEL', 'Leite UHT',          12, CURRENT_DATE + 45,  FALSE),
    (3, 'PERECIVEL',     'Queijo minas',        3, CURRENT_DATE - 1,   TRUE);
