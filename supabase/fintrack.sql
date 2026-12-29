-- Execute uma vez no SQL Editor de um projeto de demonstração.
-- A senha do usuário da aplicação aparece no resultado. Guarde-a em segredo.
BEGIN;
CREATE SCHEMA fintrack;
REVOKE ALL ON SCHEMA fintrack FROM PUBLIC;
SET LOCAL search_path = fintrack, pg_catalog;

CREATE TABLE conta (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    saldo_inicial DECIMAL(15,2) NOT NULL,
    data_referencia DATE NOT NULL,
    ativa BOOLEAN NOT NULL DEFAULT TRUE,
    CHECK (CHAR_LENGTH(TRIM(nome)) > 0)
);

CREATE TABLE categoria (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    tipo VARCHAR(12) CHECK (tipo IN ('RECEITA', 'DESPESA')) NOT NULL,
    ativa BOOLEAN NOT NULL DEFAULT TRUE,
    CHECK (CHAR_LENGTH(TRIM(nome)) > 0),
    CONSTRAINT uk_categoria_tipo UNIQUE (id, tipo)
);

CREATE TABLE lancamento (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    descricao VARCHAR(255) NOT NULL,
    tipo VARCHAR(12) CHECK (tipo IN ('RECEITA', 'DESPESA')) NOT NULL,
    valor DECIMAL(15,2) NOT NULL,
    vencimento DATE NOT NULL,
    situacao VARCHAR(12) CHECK (situacao IN ('PENDENTE', 'QUITADO', 'CANCELADO')) NOT NULL DEFAULT 'PENDENTE',
    data_liquidacao DATE,
    conta_id BIGINT NOT NULL,
    categoria_id BIGINT NOT NULL,
    CONSTRAINT fk_conta FOREIGN KEY (conta_id) REFERENCES conta(id),
    CONSTRAINT fk_categoria_tipo FOREIGN KEY (categoria_id, tipo) REFERENCES categoria(id, tipo),
    CONSTRAINT ck_descricao CHECK (CHAR_LENGTH(TRIM(descricao)) > 0),
    CONSTRAINT ck_valor CHECK (valor > 0),
    CONSTRAINT ck_liquidacao CHECK (
        (situacao = 'QUITADO' AND data_liquidacao IS NOT NULL)
        OR (situacao IN ('PENDENTE', 'CANCELADO') AND data_liquidacao IS NULL)
    )
);
CREATE INDEX ix_vencimento ON lancamento (vencimento);
CREATE INDEX ix_liquidacao ON lancamento (data_liquidacao);
CREATE INDEX ix_conta_liquidacao ON lancamento (conta_id, data_liquidacao);
CREATE TABLE feriado (
    data_local DATE PRIMARY KEY
);

CREATE TABLE recorrencia (
    id CHAR(36) PRIMARY KEY,
    descricao VARCHAR(255) NOT NULL,
    tipo VARCHAR(12) CHECK (tipo IN ('RECEITA','DESPESA')) NOT NULL,
    valor DECIMAL(15,2) NOT NULL CHECK (valor > 0),
    conta_id BIGINT NOT NULL,
    categoria_id BIGINT NOT NULL,
    inicio DATE NOT NULL,
    fim DATE,
    dia SMALLINT,
    ativa BOOLEAN NOT NULL DEFAULT TRUE,
    CHECK (fim IS NULL OR fim >= inicio),
    CHECK (EXTRACT(DAY FROM inicio) = 1 AND (fim IS NULL OR EXTRACT(DAY FROM fim) = 1)),
    CHECK ((dia IS NULL AND tipo = 'RECEITA') OR (dia IS NOT NULL AND dia BETWEEN 1 AND 31)),
    FOREIGN KEY (conta_id) REFERENCES conta(id),
    FOREIGN KEY (categoria_id,tipo) REFERENCES categoria(id,tipo)
);

CREATE TABLE contrato (
    id CHAR(36) PRIMARY KEY,
    descricao VARCHAR(255) NOT NULL,
    total DECIMAL(15,2) NOT NULL CHECK (total > 0),
    quantidade INT NOT NULL, CHECK (quantidade > 0 AND quantidade <= total * 100),
    primeiro_vencimento DATE NOT NULL
);

CREATE TABLE meta (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(60) NOT NULL,
    alvo DECIMAL(15,2) NOT NULL CHECK (alvo > 0),
    atual DECIMAL(15,2) NOT NULL DEFAULT 0 CHECK (atual >= 0),
    CHECK (CHAR_LENGTH(TRIM(nome)) > 0)
);

ALTER TABLE lancamento
    ADD recorrencia_id CHAR(36),
    ADD mes_referencia DATE,
    ADD contrato_id CHAR(36),
    ADD parcela INT,
    ADD FOREIGN KEY (recorrencia_id) REFERENCES recorrencia(id),
    ADD FOREIGN KEY (contrato_id) REFERENCES contrato(id),
    ADD UNIQUE (recorrencia_id, mes_referencia),
    ADD UNIQUE (contrato_id, parcela),
    ADD CHECK ((recorrencia_id IS NULL) = (mes_referencia IS NULL)),
    ADD CHECK ((contrato_id IS NULL) = (parcela IS NULL)),
    ADD CHECK (recorrencia_id IS NULL OR contrato_id IS NULL),
    ADD CHECK (EXTRACT(DAY FROM mes_referencia) = 1),
    ADD CHECK (parcela > 0);

-- Demonstração de outubro de 2026. IDs gerados no esquema novo.


INSERT INTO conta (nome, saldo_inicial, data_referencia)
VALUES ('Conta corrente', 1000.00, '2026-10-01');

INSERT INTO categoria (nome, tipo) VALUES ('Trabalho', 'RECEITA');
INSERT INTO categoria (nome, tipo) VALUES ('Compras', 'DESPESA');
INSERT INTO categoria (nome, tipo) VALUES ('Alimentação', 'DESPESA');
INSERT INTO categoria (nome, tipo) VALUES ('Assinaturas', 'DESPESA');

INSERT INTO lancamento
    (descricao, tipo, valor, vencimento, situacao, data_liquidacao, conta_id, categoria_id)
VALUES
    ('Salário de outubro', 'RECEITA', 3000.00, '2026-10-05', 'QUITADO', '2026-10-05', 1, 1),
    ('Compra pontual', 'DESPESA', 180.00, '2026-10-06', 'QUITADO', '2026-10-06', 1, 2),
    ('Lanche 1', 'DESPESA', 25.00, '2026-10-07', 'QUITADO', '2026-10-07', 1, 3),
    ('Assinatura A', 'DESPESA', 30.00, '2026-10-08', 'QUITADO', '2026-10-08', 1, 4),
    ('Lanche 2', 'DESPESA', 35.00, '2026-10-10', 'QUITADO', '2026-10-10', 1, 3),
    ('Assinatura B', 'DESPESA', 20.00, '2026-10-15', 'PENDENTE', NULL, 1, 4);


-- A aplicação usa JDBC e um usuário restrito, sem expor as tabelas na API pública.
CREATE ROLE fintrack_app LOGIN;
GRANT USAGE ON SCHEMA fintrack TO fintrack_app;
GRANT SELECT ON ALL TABLES IN SCHEMA fintrack TO fintrack_app;
GRANT INSERT, UPDATE ON lancamento, recorrencia TO fintrack_app;
GRANT INSERT ON contrato TO fintrack_app;
GRANT INSERT, DELETE ON feriado TO fintrack_app;
GRANT INSERT, UPDATE, DELETE ON meta TO fintrack_app;
-- O PostgreSQL exige permissão de UPDATE para as leituras FOR SHARE.
GRANT INSERT, UPDATE (ativa) ON conta, categoria TO fintrack_app;
GRANT USAGE ON ALL SEQUENCES IN SCHEMA fintrack TO fintrack_app;
ALTER ROLE fintrack_app SET search_path = fintrack, pg_catalog;

DO $$
DECLARE senha text := replace(gen_random_uuid()::text, '-', '');
BEGIN
    EXECUTE format('ALTER ROLE fintrack_app PASSWORD %L', senha);
    PERFORM set_config('fintrack.senha_temporaria', senha, true);
END $$;
SELECT current_setting('fintrack.senha_temporaria') AS senha_fintrack_app;
COMMIT;
