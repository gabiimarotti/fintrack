package br.com.fintrack;

import java.math.BigDecimal;
import java.time.LocalDate;

public class LancamentoTest {
    public static void main(String[] args) {
        for (TipoLancamento tipo : TipoLancamento.values()) {
            Lancamento lancamento = new Lancamento(
                "Exemplo", tipo, new BigDecimal("25.00"), LocalDate.now().plusDays(5)
            );
            conferir(lancamento.getSituacao() == SituacaoLancamento.PENDENTE);
            conferir(lancamento.getDataLiquidacao() == null);

            esperarErro(IllegalArgumentException.class, () -> lancamento.quitar(null));
            esperarErro(IllegalArgumentException.class,
                () -> lancamento.quitar(LocalDate.now().plusDays(1)));
            conferir(lancamento.getSituacao() == SituacaoLancamento.PENDENTE);
            conferir(lancamento.getDataLiquidacao() == null);

            LocalDate dataReal = LocalDate.now().minusDays(1);
            lancamento.quitar(dataReal);
            conferir(lancamento.getSituacao() == SituacaoLancamento.QUITADO);
            conferir(dataReal.equals(lancamento.getDataLiquidacao()));
            lancamento.reverterQuitacao();
            conferir(lancamento.getSituacao() == SituacaoLancamento.PENDENTE);
            conferir(lancamento.getDataLiquidacao() == null);
            esperarErro(IllegalStateException.class, lancamento::reverterQuitacao);
            lancamento.quitar(dataReal);
            conferir(lancamento.getSituacao() == SituacaoLancamento.QUITADO);
            conferir(dataReal.equals(lancamento.getDataLiquidacao()));
            esperarErro(IllegalStateException.class, lancamento::cancelar);
            esperarErro(IllegalStateException.class, () -> lancamento.quitar(LocalDate.now()));
            conferir(dataReal.equals(lancamento.getDataLiquidacao()));
            lancamento.reverterQuitacao();
            lancamento.cancelar();
            conferir(lancamento.getSituacao() == SituacaoLancamento.CANCELADO);
            conferir(lancamento.getDataLiquidacao() == null);
            esperarErro(IllegalStateException.class, lancamento::cancelar);
            esperarErro(IllegalStateException.class, lancamento::reverterQuitacao);
            esperarErro(IllegalStateException.class, () -> lancamento.quitar(dataReal));
        }
        esperarErro(IllegalArgumentException.class, () -> new Lancamento(
            "Exemplo", TipoLancamento.DESPESA, BigDecimal.ZERO, LocalDate.now()
        ));
        System.out.println("Testes de lançamento passaram.");
    }

    private static void conferir(boolean condicao) {
        if (!condicao) {
            throw new AssertionError("Resultado inesperado.");
        }
    }

    private static void esperarErro(Class<? extends RuntimeException> tipo, Runnable acao) {
        try {
            acao.run();
        } catch (RuntimeException erro) {
            if (tipo.isInstance(erro)) {
                return;
            }
            throw erro;
        }
        throw new AssertionError("Era esperado " + tipo.getSimpleName());
    }
}
