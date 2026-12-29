package br.com.fintrack;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public class ResumoMensalTest {
    public static void main(String[] args) {
        LancamentoRepository repository = new LancamentoRepositoryEmMemoria();
        ResumoMensalService resumo = new ResumoMensalService(repository);
        YearMonth mes = YearMonth.now().minusMonths(1);
        conferirValor("0.00", resumo.resultadoRealizado(mes));

        // Vencimento em outro mês. Os totais devem usar a liquidação.
        Lancamento receita = criar(TipoLancamento.RECEITA, "100.10", mes.minusMonths(1).atDay(10));
        receita.quitar(mes.atDay(1));
        repository.salvar(receita);
        repository.salvar(receita);
        conferir(repository.listar().size() == 1, "Salvar o mesmo objeto duplicou o lançamento.");

        Lancamento despesa = criar(TipoLancamento.DESPESA, "25.05", mes.plusMonths(1).atDay(10));
        despesa.quitar(mes.atEndOfMonth());
        repository.salvar(despesa);
        repository.salvar(criar(TipoLancamento.DESPESA, "500.00", mes.atDay(10)));

        Lancamento foraDoMes = criar(TipoLancamento.RECEITA, "900.00", mes.atDay(10));
        foraDoMes.quitar(mes.plusMonths(1).atDay(1));
        repository.salvar(foraDoMes);
        Lancamento mesAnterior = criar(TipoLancamento.DESPESA, "800.00", mes.atDay(10));
        mesAnterior.quitar(mes.minusMonths(1).atEndOfMonth());
        repository.salvar(mesAnterior);

        conferirValor("100.10", resumo.totalRealizado(mes, TipoLancamento.RECEITA));
        conferirValor("25.05", resumo.totalRealizado(mes, TipoLancamento.DESPESA));
        conferirValor("75.05", resumo.resultadoRealizado(mes));

        despesa.reverterQuitacao();
        repository.salvar(despesa);
        conferirValor("100.10", resumo.resultadoRealizado(mes));
        despesa.quitar(mes.atDay(15));
        repository.salvar(despesa);
        conferirValor("75.05", resumo.resultadoRealizado(mes));

        List<Lancamento> lista = repository.listar();
        esperarErro(UnsupportedOperationException.class, lista::clear);
        // Dois objetos com dados iguais podem representar duas despesas reais.
        repository.salvar(criar(TipoLancamento.DESPESA, "500.00", mes.atDay(10)));
        conferir(lista.size() == 5, "Uma consulta anterior foi alterada pela inclusão posterior.");
        conferir(repository.listar().size() == 6, "Lançamentos distintos foram indevidamente unidos.");
        conferir(new LancamentoRepositoryEmMemoria().listar().isEmpty(), "Repositórios compartilharam dados.");
        esperarErro(NullPointerException.class, () -> repository.salvar(null));
        esperarErro(NullPointerException.class, () -> new ResumoMensalService(null));
        esperarErro(NullPointerException.class, () -> resumo.totalRealizado(null, TipoLancamento.RECEITA));
        esperarErro(NullPointerException.class, () -> resumo.totalRealizado(mes, null));
        System.out.println("Testes de repositório e resumo mensal passaram.");
    }

    private static Lancamento criar(TipoLancamento tipo, String valor, LocalDate vencimento) {
        return new Lancamento("Exemplo fictício", tipo, new BigDecimal(valor), vencimento);
    }

    private static void conferirValor(String esperado, BigDecimal atual) {
        conferir(new BigDecimal(esperado).compareTo(atual) == 0,
            "Esperado " + esperado + ", encontrado " + atual);
    }

    private static void conferir(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new AssertionError(mensagem);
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
