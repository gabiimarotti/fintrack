package br.com.fintrack;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Conta {
    private final String nome;
    private final BigDecimal saldoInicial;
    private final LocalDate dataReferencia;
    private boolean ativa = true;

    public Conta(String nome, BigDecimal saldoInicial, LocalDate dataReferencia) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome da conta é obrigatório.");
        }
        if (saldoInicial == null || saldoInicial.scale() > 2) {
            throw new IllegalArgumentException("Informe um saldo inicial com até duas casas decimais.");
        }
        if (dataReferencia == null) {
            throw new IllegalArgumentException("A data de referência é obrigatória.");
        }
        this.nome = nome.trim();
        this.saldoInicial = saldoInicial;
        this.dataReferencia = dataReferencia;
    }

    public String getNome() {
        return nome;
    }

    public BigDecimal getSaldoInicial() {
        return saldoInicial;
    }

    public LocalDate getDataReferencia() {
        return dataReferencia;
    }

    public boolean isAtiva() {
        return ativa;
    }

    public void arquivar() {
        this.ativa = false;
    }
}
