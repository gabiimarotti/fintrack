package br.com.fintrack;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Lancamento {
    private final String descricao;
    private final BigDecimal valor;
    private final LocalDate vencimento;
    private final TipoLancamento tipo;
    private SituacaoLancamento situacao = SituacaoLancamento.PENDENTE;
    private LocalDate dataLiquidacao;
    private final Conta conta;
    private final Categoria categoria;
   
    /** Construtor dos exercícios iniciais. Prefira informar conta e categoria. */
    @Deprecated
    public Lancamento(String descricao, TipoLancamento tipo, BigDecimal valor, LocalDate vencimento) {
        this(descricao, tipo, valor, vencimento, null, null, false);
    }

    public Lancamento(String descricao, TipoLancamento tipo, BigDecimal valor, LocalDate vencimento,
                      Conta conta, Categoria categoria) {
        this(descricao, tipo, valor, vencimento, conta, categoria, true);
    }

    private Lancamento(String descricao, TipoLancamento tipo, BigDecimal valor, LocalDate vencimento,
                       Conta conta, Categoria categoria, boolean validarVinculos) {

        if (descricao == null || descricao.isBlank()) {
            throw new IllegalArgumentException("A descrição é obrigatória.");
        }

        if (valor == null || valor.signum() <= 0) {
            throw new IllegalArgumentException("O valor deve ser positivo.");
        }

        if (valor.scale() > 2) {
            throw new IllegalArgumentException(
                "O valor deve ter até duas casas decimais."
            );
        }

        if (vencimento == null) {
            throw new IllegalArgumentException("O vencimento é obrigatório.");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("O tipo é obrigatório.");
        }
        if (validarVinculos) {
            if (conta == null || categoria == null) {
                throw new IllegalArgumentException("A conta e a categoria são obrigatórias.");
            }
            if (!conta.isAtiva() || !categoria.isAtiva()) {
                throw new IllegalArgumentException("A conta e a categoria devem estar ativas.");
            }
            if (categoria.getTipo() != tipo) {
                throw new IllegalArgumentException("A categoria deve ser compatível com o tipo do lançamento.");
            }
            if (vencimento.isBefore(conta.getDataReferencia())) {
                throw new IllegalArgumentException("O vencimento deve ser a partir da referência da conta.");
            }
        }

        this.tipo = tipo;
        this.descricao = descricao.trim();
        this.valor = valor;
        this.vencimento = vencimento;
        this.conta = conta;
        this.categoria = categoria;
    }

    public String getDescricao() {
        return descricao;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public LocalDate getVencimento() {
        return vencimento;
    }

    public TipoLancamento getTipo() {
        return tipo;
    }

    public Conta getConta() {
        return conta;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public SituacaoLancamento getSituacao() {
        return situacao;
    }

    public LocalDate getDataLiquidacao() {
        return dataLiquidacao;
    }

    public void quitar(LocalDate dataLiquidacao) {
        situacao = situacao.quitar(dataLiquidacao, conta == null ? null : conta.getDataReferencia());
        this.dataLiquidacao = dataLiquidacao;
    }

    public void reverterQuitacao() {
        situacao = situacao.reverter();
        dataLiquidacao = null;
    }

    public void cancelar() {
        situacao = situacao.cancelar();
    }
}
