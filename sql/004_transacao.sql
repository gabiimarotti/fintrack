-- Exemplo do console Java. Execute em uma sessão sem transação aberta.
START TRANSACTION;
INSERT INTO conta (nome, saldo_inicial, data_referencia)
VALUES ('Exemplo Java', 1000.00, CURRENT_DATE);
SET @id_conta = LAST_INSERT_ID();
INSERT INTO categoria (nome, tipo) VALUES ('Trabalho', 'RECEITA');
SET @id_receita = LAST_INSERT_ID();
INSERT INTO categoria (nome, tipo) VALUES ('Alimentação', 'DESPESA');
SET @id_despesa = LAST_INSERT_ID();

INSERT INTO lancamento (descricao, tipo, valor, vencimento, conta_id, categoria_id)
VALUES ('Lanche', 'DESPESA', 25.00, CURRENT_DATE, @id_conta, @id_despesa);
SET @lanche = LAST_INSERT_ID();
INSERT INTO lancamento (descricao, tipo, valor, vencimento, conta_id, categoria_id)
VALUES ('Salário fictício', 'RECEITA', 3000.00, CURRENT_DATE, @id_conta, @id_receita);

UPDATE lancamento SET situacao = 'QUITADO', data_liquidacao = CURRENT_DATE
WHERE conta_id = @id_conta AND situacao = 'PENDENTE';

-- Resultado 2975.00 e saldo 3975.00.
SELECT SUM(IF(l.tipo = 'RECEITA', l.valor, -l.valor)) AS resultado,
       c.saldo_inicial + SUM(IF(l.tipo = 'RECEITA', l.valor, -l.valor)) AS saldo
FROM conta c JOIN lancamento l ON l.conta_id = c.id
WHERE c.id = @id_conta AND l.situacao = 'QUITADO'
GROUP BY c.id, c.saldo_inicial;

UPDATE lancamento SET situacao = 'PENDENTE', data_liquidacao = NULL
WHERE id = @lanche AND situacao = 'QUITADO';

-- Resultado 3000.00 e saldo 4000.00.
SELECT SUM(IF(l.tipo = 'RECEITA', l.valor, -l.valor)) AS resultado,
       c.saldo_inicial + SUM(IF(l.tipo = 'RECEITA', l.valor, -l.valor)) AS saldo
FROM conta c JOIN lancamento l ON l.conta_id = c.id
WHERE c.id = @id_conta AND l.situacao = 'QUITADO'
GROUP BY c.id, c.saldo_inicial;

ROLLBACK;
SELECT COUNT(*) AS registros_do_exemplo_restantes FROM conta WHERE id = @id_conta;
