package br.com.fintrack;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Objects;

public class ResumoMensalService {
    private final LancamentoRepository repository;

    public ResumoMensalService(LancamentoRepository repository) {
        this.repository = Objects.requireNonNull(repository, "O repositório é obrigatório.");
    }

    public BigDecimal totalRealizado(YearMonth mes, TipoLancamento tipo) {
        Objects.requireNonNull(mes, "O mês é obrigatório.");
        Objects.requireNonNull(tipo, "O tipo é obrigatório.");

        return repository.listar().stream()
            .filter(lancamento -> lancamento.getSituacao() == SituacaoLancamento.QUITADO)
            .filter(lancamento -> lancamento.getTipo() == tipo)
            .filter(lancamento -> YearMonth.from(lancamento.getDataLiquidacao()).equals(mes))
            .map(Lancamento::getValor)
            .reduce(new BigDecimal("0.00"), BigDecimal::add);
    }

    public BigDecimal resultadoRealizado(YearMonth mes) {
        return totalRealizado(mes, TipoLancamento.RECEITA)
            .subtract(totalRealizado(mes, TipoLancamento.DESPESA));
    }
}
