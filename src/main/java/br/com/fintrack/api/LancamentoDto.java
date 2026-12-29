package br.com.fintrack.api;

import br.com.fintrack.TipoLancamento;
import java.math.BigDecimal;
import java.time.LocalDate;

public record LancamentoDto(long id, String descricao, TipoLancamento tipo, BigDecimal valor,
                            LocalDate vencimento, Long contaId, Long categoriaId,
                            String situacao, LocalDate dataLiquidacao) {
    public record Novo(String descricao, TipoLancamento tipo, BigDecimal valor,
                       LocalDate vencimento, Long contaId, Long categoriaId) {}
}
