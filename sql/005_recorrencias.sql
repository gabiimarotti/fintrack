-- Aplicar uma vez após 001_estrutura.sql, inclusive em bancos já populados.
CREATE TABLE feriado (
    data_local DATE PRIMARY KEY
) ENGINE=InnoDB;

CREATE TABLE recorrencia (
    id CHAR(36) PRIMARY KEY,
    descricao VARCHAR(255) NOT NULL,
    tipo ENUM('RECEITA','DESPESA') NOT NULL,
    valor DECIMAL(15,2) NOT NULL CHECK (valor > 0),
    conta_id BIGINT NOT NULL,
    categoria_id BIGINT NOT NULL,
    inicio DATE NOT NULL,
    fim DATE,
    dia TINYINT,
    ativa BOOLEAN NOT NULL DEFAULT TRUE,
    CHECK (fim IS NULL OR fim >= inicio),
    CHECK (DAY(inicio) = 1 AND (fim IS NULL OR DAY(fim) = 1)),
    CHECK ((dia IS NULL AND tipo = 'RECEITA') OR (dia IS NOT NULL AND dia BETWEEN 1 AND 31)),
    FOREIGN KEY (conta_id) REFERENCES conta(id),
    FOREIGN KEY (categoria_id,tipo) REFERENCES categoria(id,tipo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE contrato (
    id CHAR(36) PRIMARY KEY,
    descricao VARCHAR(255) NOT NULL,
    total DECIMAL(15,2) NOT NULL CHECK (total > 0),
    quantidade INT NOT NULL, CHECK (quantidade > 0 AND quantidade <= total * 100),
    primeiro_vencimento DATE NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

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
    ADD CHECK (DAY(mes_referencia) = 1),
    ADD CHECK (parcela > 0);
