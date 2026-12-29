BEGIN READ ONLY;
SET LOCAL search_path = fintrack, pg_catalog;
SELECT current_user AS usuario, current_schema AS esquema;
SELECT tabela, has_table_privilege('fintrack.' || tabela, 'SELECT') AS leitura
FROM unnest(ARRAY['conta','categoria','lancamento','recorrencia','contrato','feriado']) AS tabela;
SELECT (SELECT count(*) FROM conta) AS contas,
       (SELECT count(*) FROM categoria) AS categorias,
       (SELECT count(*) FROM lancamento) AS lancamentos,
       (SELECT count(*) FROM recorrencia) AS recorrencias,
       (SELECT count(*) FROM contrato) AS contratos,
       (SELECT count(*) FROM feriado) AS feriados;
ROLLBACK;
