package br.com.fintrack;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public class SaldoContaService {
    private final LancamentoRepository repository;

    public SaldoContaService(LancamentoRepository repository) {
        this.repository = Objects.requireNonNull(repository, "O repositório é obrigatório.");
    }

    public BigDecimal calcular(Conta conta, LocalDate dataConsulta) {
        Objects.requireNonNull(conta, "A conta é obrigatória.");
        Objects.requireNonNull(dataConsulta, "A data de consulta é obrigatória.");
        if (dataConsulta.isBefore(conta.getDataReferencia())) {
            throw new IllegalArgumentException("A consulta deve ser a partir da referência da conta.");
        }

        BigDecimal movimentos = repository.listar().stream()
            .filter(lancamento -> lancamento.getConta() == conta)
            .filter(lancamento -> lancamento.getSituacao() == SituacaoLancamento.QUITADO)
            .filter(lancamento -> !lancamento.getDataLiquidacao().isAfter(dataConsulta))
            .map(lancamento -> lancamento.getTipo() == TipoLancamento.RECEITA
                ? lancamento.getValor() : lancamento.getValor().negate())
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return conta.getSaldoInicial().add(movimentos);
    }
}
