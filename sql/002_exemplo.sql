-- Execute uma vez no banco de demonstração vazio, após 001_estrutura.sql.
START TRANSACTION;

INSERT INTO conta (nome, saldo_inicial, data_referencia)
VALUES ('Conta corrente', 1000.00, '2026-10-01');
SET @conta = LAST_INSERT_ID();

INSERT INTO categoria (nome, tipo) VALUES ('Trabalho', 'RECEITA');
SET @trabalho = LAST_INSERT_ID();
INSERT INTO categoria (nome, tipo) VALUES ('Compras', 'DESPESA');
SET @compras = LAST_INSERT_ID();
INSERT INTO categoria (nome, tipo) VALUES ('Alimentação', 'DESPESA');
SET @alimentacao = LAST_INSERT_ID();
INSERT INTO categoria (nome, tipo) VALUES ('Assinaturas', 'DESPESA');
SET @assinaturas = LAST_INSERT_ID();

INSERT INTO lancamento
    (descricao, tipo, valor, vencimento, situacao, data_liquidacao, conta_id, categoria_id)
VALUES
    ('Salário de outubro', 'RECEITA', 3000.00, '2026-10-05', 'QUITADO', '2026-10-05', @conta, @trabalho),
    ('Compra pontual', 'DESPESA', 180.00, '2026-10-06', 'QUITADO', '2026-10-06', @conta, @compras),
    ('Lanche 1', 'DESPESA', 25.00, '2026-10-07', 'QUITADO', '2026-10-07', @conta, @alimentacao),
    ('Assinatura A', 'DESPESA', 30.00, '2026-10-08', 'QUITADO', '2026-10-08', @conta, @assinaturas),
    ('Lanche 2', 'DESPESA', 35.00, '2026-10-10', 'QUITADO', '2026-10-10', @conta, @alimentacao),
    ('Assinatura B', 'DESPESA', 20.00, '2026-10-15', 'PENDENTE', NULL, @conta, @assinaturas);
COMMIT;
