package br.com.fintrack;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ContaCategoriaTest {
    public static void main(String[] args) {
        LocalDate referencia = LocalDate.now().minusDays(10);
        Conta conta = new Conta(" Corrente ", new BigDecimal("100.00"), referencia);
        Conta outraConta = new Conta("Corrente", new BigDecimal("-10.00"), referencia);
        Categoria receita = new Categoria(" Trabalho ", TipoLancamento.RECEITA);
        Categoria despesa = new Categoria("Alimentação", TipoLancamento.DESPESA);
        conferir(conta.getNome().equals("Corrente"));
        conferir(receita.getNome().equals("Trabalho"));
        conferir(receita.getTipo() == TipoLancamento.RECEITA);
        conferir(conta.isAtiva() && receita.isAtiva());

        esperarErro(IllegalArgumentException.class, () -> new Conta(" ", BigDecimal.ZERO, referencia));
        esperarErro(IllegalArgumentException.class, () -> new Conta(null, BigDecimal.ZERO, referencia));
        esperarErro(IllegalArgumentException.class, () -> new Conta("Conta", null, referencia));
        esperarErro(IllegalArgumentException.class,
            () -> new Conta("Conta", new BigDecimal("1.001"), referencia));
        esperarErro(IllegalArgumentException.class, () -> new Conta("Conta", BigDecimal.ZERO, null));
        esperarErro(IllegalArgumentException.class, () -> new Categoria(" ", TipoLancamento.DESPESA));
        esperarErro(IllegalArgumentException.class, () -> new Categoria(null, TipoLancamento.DESPESA));
        esperarErro(IllegalArgumentException.class, () -> new Categoria("Categoria", null));
        esperarErro(IllegalArgumentException.class, () -> criar("1.00", referencia, conta, null));
        esperarErro(IllegalArgumentException.class, () -> criar("1.00", referencia, null, receita));
        esperarErro(IllegalArgumentException.class, () -> new Lancamento(
            "Inválido", TipoLancamento.DESPESA, BigDecimal.ONE, referencia, conta, receita));
        esperarErro(IllegalArgumentException.class,
            () -> criar("1.00", referencia.minusDays(1), conta, receita));

        Lancamento entrada = criar("50.10", referencia, conta, receita);
        conferir(entrada.getConta() == conta && entrada.getCategoria() == receita);
        esperarErro(IllegalArgumentException.class, () -> entrada.quitar(referencia.minusDays(1)));
        conferir(entrada.getSituacao() == SituacaoLancamento.PENDENTE);
        conferir(entrada.getDataLiquidacao() == null);
        entrada.quitar(referencia);

        Lancamento saida = criar("20.05", referencia.plusDays(1), conta, despesa);
        saida.quitar(referencia.plusDays(1));
        Lancamento entradaPosterior = criar("30.00", referencia.plusDays(5), conta, receita);
        entradaPosterior.quitar(referencia.plusDays(5));
        Lancamento pendente = criar("900.00", referencia, conta, despesa);
        Lancamento outraEntrada = criar("800.00", referencia, outraConta, receita);
        outraEntrada.quitar(referencia);

        LancamentoRepository repository = new LancamentoRepositoryEmMemoria();
        SaldoContaService saldo = new SaldoContaService(repository);
        conferirValor("100.00", saldo.calcular(conta, referencia));
        for (Lancamento lancamento : new Lancamento[]{entrada, saida, entradaPosterior, pendente, outraEntrada}) {
            repository.salvar(lancamento);
        }
        conferirValor("150.10", saldo.calcular(conta, referencia));
        conferirValor("130.05", saldo.calcular(conta, referencia.plusDays(1)));
        conferirValor("160.05", saldo.calcular(conta, LocalDate.now()));
        conferirValor("790.00", saldo.calcular(outraConta, LocalDate.now()));
        saida.reverterQuitacao();
        conferirValor("180.10", saldo.calcular(conta, LocalDate.now()));
        saida.quitar(referencia.plusDays(2));
        conferirValor("160.05", saldo.calcular(conta, LocalDate.now()));

        conta.arquivar();
        despesa.arquivar();
        conferir(!conta.isAtiva() && !despesa.isAtiva());
        conferirValor("160.05", saldo.calcular(conta, LocalDate.now()));
        esperarErro(IllegalArgumentException.class, () -> criar("1.00", referencia, conta, receita));
        esperarErro(IllegalArgumentException.class, () -> criar("1.00", referencia, outraConta, despesa));
        // Arquivar impede novos vínculos e preserva as operações dos lançamentos existentes.
        pendente.quitar(referencia.plusDays(3));
        conferirValor("-739.95", saldo.calcular(conta, LocalDate.now()));
        esperarErro(IllegalArgumentException.class, () -> saldo.calcular(conta, referencia.minusDays(1)));
        esperarErro(NullPointerException.class, () -> saldo.calcular(null, referencia));
        esperarErro(NullPointerException.class, () -> saldo.calcular(conta, null));
        esperarErro(NullPointerException.class, () -> new SaldoContaService(null));
        System.out.println("Testes de contas, categorias e saldo passaram.");
    }

    private static Lancamento criar(String valor, LocalDate vencimento, Conta conta, Categoria categoria) {
        return new Lancamento("Exemplo fictício", categoria == null ? TipoLancamento.RECEITA : categoria.getTipo(),
            new BigDecimal(valor), vencimento, conta, categoria);
    }

    private static void conferirValor(String esperado, BigDecimal atual) {
        conferir(new BigDecimal(esperado).compareTo(atual) == 0);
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
