SET @inicio = DATE '2026-10-01';
SET @fim = @inicio + INTERVAL 1 MONTH;
SET @consulta = DATE '2026-10-12';

-- Compromissos do mês, inclusive os já quitados.
SELECT l.descricao, c.nome AS conta, cat.nome AS categoria, l.tipo,
       l.valor, l.vencimento, l.situacao, l.data_liquidacao
FROM lancamento l
JOIN conta c ON c.id = l.conta_id
JOIN categoria cat ON cat.id = l.categoria_id
WHERE l.vencimento >= @inicio AND l.vencimento < @fim
  AND l.situacao <> 'CANCELADO'
ORDER BY l.vencimento, l.id;

-- O realizado segue a liquidação. As pendências seguem o vencimento.
WITH movimentos AS (
    SELECT tipo, valor, situacao FROM lancamento
    WHERE situacao = 'QUITADO' AND data_liquidacao >= @inicio AND data_liquidacao < @fim
    UNION ALL
    SELECT tipo, valor, situacao FROM lancamento
    WHERE situacao = 'PENDENTE' AND vencimento >= @inicio AND vencimento < @fim
), totais AS (
    SELECT COALESCE(SUM(IF(tipo = 'RECEITA' AND situacao = 'QUITADO', valor, 0)), 0) AS recebido,
           COALESCE(SUM(IF(tipo = 'DESPESA' AND situacao = 'QUITADO', valor, 0)), 0) AS pago,
           COALESCE(SUM(IF(tipo = 'RECEITA' AND situacao = 'PENDENTE', valor, 0)), 0) AS a_receber,
           COALESCE(SUM(IF(tipo = 'DESPESA' AND situacao = 'PENDENTE', valor, 0)), 0) AS a_pagar
    FROM movimentos
)
SELECT recebido, pago, a_receber, a_pagar, recebido - pago AS realizado,
       recebido - pago + a_receber - a_pagar AS previsto
FROM totais;

SELECT cat.nome, SUM(l.valor) AS despesas_pagas
FROM lancamento l
JOIN categoria cat ON cat.id = l.categoria_id
WHERE l.tipo = 'DESPESA' AND l.situacao = 'QUITADO'
  AND l.data_liquidacao >= @inicio AND l.data_liquidacao < @fim
GROUP BY cat.id, cat.nome
ORDER BY despesas_pagas DESC, cat.id;

-- LEFT JOIN preserva contas sem movimentos. Inclui os dois dias de limite.
SELECT c.id, c.nome, c.saldo_inicial +
       COALESCE(SUM(IF(l.tipo = 'RECEITA', l.valor, -l.valor)), 0) AS saldo
FROM conta c
LEFT JOIN lancamento l ON l.conta_id = c.id AND l.situacao = 'QUITADO'
    AND l.data_liquidacao BETWEEN c.data_referencia AND @consulta
WHERE c.data_referencia <= @consulta
GROUP BY c.id, c.nome, c.saldo_inicial
ORDER BY c.id;
