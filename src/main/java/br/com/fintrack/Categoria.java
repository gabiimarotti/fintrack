package br.com.fintrack;

public class Categoria {
    private final String nome;
    private final TipoLancamento tipo;
    private boolean ativa = true;

    public Categoria(String nome, TipoLancamento tipo) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome da categoria é obrigatório.");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("O tipo da categoria é obrigatório.");
        }
        this.nome = nome.trim();
        this.tipo = tipo;
    }

    public String getNome() {
        return nome;
    }

    public TipoLancamento getTipo() {
        return tipo;
    }

    public boolean isAtiva() {
        return ativa;
    }

    public void arquivar() {
        this.ativa = false;
    }
}
