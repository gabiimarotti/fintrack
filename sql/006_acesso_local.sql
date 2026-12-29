-- Execute uma vez como administrador após 001 e 005 no banco fintrack.
-- Guarde a senha exibida pelo MySQL em seu gerenciador de senhas.
CREATE USER 'fintrack_local'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
GRANT SELECT ON fintrack.* TO 'fintrack_local'@'localhost';
GRANT INSERT, UPDATE (ativa) ON fintrack.conta TO 'fintrack_local'@'localhost';
GRANT INSERT, UPDATE (ativa) ON fintrack.categoria TO 'fintrack_local'@'localhost';
GRANT INSERT, UPDATE ON fintrack.lancamento TO 'fintrack_local'@'localhost';
GRANT INSERT, UPDATE ON fintrack.recorrencia TO 'fintrack_local'@'localhost';
GRANT INSERT ON fintrack.contrato TO 'fintrack_local'@'localhost';
GRANT INSERT, UPDATE, DELETE ON fintrack.feriado TO 'fintrack_local'@'localhost';
