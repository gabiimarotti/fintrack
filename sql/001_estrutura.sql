-- MySQL 8.4. Selecione um banco vazio antes de executar.
CREATE TABLE conta (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    saldo_inicial DECIMAL(15,2) NOT NULL,
    data_referencia DATE NOT NULL,
    ativa BOOLEAN NOT NULL DEFAULT TRUE,
    CHECK (CHAR_LENGTH(TRIM(nome)) > 0),
    CHECK (ativa IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE categoria (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    tipo ENUM('RECEITA', 'DESPESA') NOT NULL,
    ativa BOOLEAN NOT NULL DEFAULT TRUE,
    CHECK (CHAR_LENGTH(TRIM(nome)) > 0),
    CHECK (ativa IN (0, 1)),
    UNIQUE KEY uk_categoria_tipo (id, tipo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE lancamento (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    descricao VARCHAR(255) NOT NULL,
    tipo ENUM('RECEITA', 'DESPESA') NOT NULL,
    valor DECIMAL(15,2) NOT NULL,
    vencimento DATE NOT NULL,
    situacao ENUM('PENDENTE', 'QUITADO', 'CANCELADO') NOT NULL DEFAULT 'PENDENTE',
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
    ),
    INDEX ix_vencimento (vencimento),
    INDEX ix_liquidacao (data_liquidacao),
    INDEX ix_conta_liquidacao (conta_id, data_liquidacao)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
