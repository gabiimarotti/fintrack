package br.com.fintrack;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

public class FinTrack {

    public static void main(String[] args) {
        Conta conta = new Conta("Conta corrente", new BigDecimal("1000.00"), LocalDate.now());
        Categoria alimentacao = new Categoria("Alimentação", TipoLancamento.DESPESA);
        Categoria trabalho = new Categoria("Trabalho", TipoLancamento.RECEITA);
        Lancamento lanche = new Lancamento(
            "Lanche", TipoLancamento.DESPESA, new BigDecimal("25.00"), LocalDate.now(),
            conta, alimentacao
        );

        System.out.println(lanche.getDescricao());
        System.out.println(lanche.getValor());
        System.out.println(lanche.getVencimento());
        System.out.println(lanche.getTipo());
        System.out.println("Situação inicial: " + lanche.getSituacao());

        lanche.quitar(LocalDate.now());
        System.out.println("Após confirmar o pagamento: " + lanche.getSituacao());
        System.out.println("Data real: " + lanche.getDataLiquidacao());

        LancamentoRepository repository = new LancamentoRepositoryEmMemoria();
        repository.salvar(lanche);

        Lancamento salario = new Lancamento(
            "Salário fictício", TipoLancamento.RECEITA, new BigDecimal("3000.00"), LocalDate.now(),
            conta, trabalho
        );
        salario.quitar(LocalDate.now());
        repository.salvar(salario);

        ResumoMensalService resumo = new ResumoMensalService(repository);
        YearMonth mes = YearMonth.now();
        System.out.println("Despesas realizadas: " + resumo.totalRealizado(mes, TipoLancamento.DESPESA));
        System.out.println("Resultado realizado do mês: " + resumo.resultadoRealizado(mes));
        SaldoContaService saldo = new SaldoContaService(repository);
        System.out.println("Saldo da conta: " + saldo.calcular(conta, LocalDate.now()));

        lanche.reverterQuitacao();
        repository.salvar(lanche);
        System.out.println("Situação após reversão: " + lanche.getSituacao());
        System.out.println("Resultado após reversão: " + resumo.resultadoRealizado(mes));
        System.out.println("Saldo após reversão: " + saldo.calcular(conta, LocalDate.now()));
    }
}
