package br.com.fintrack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class LancamentoRepositoryEmMemoria implements LancamentoRepository {
    private final List<Lancamento> lancamentos = new ArrayList<>();

    @Override
    public void salvar(Lancamento lancamento) {
        Objects.requireNonNull(lancamento, "O lançamento é obrigatório.");
        if (!lancamentos.contains(lancamento)) {
            lancamentos.add(lancamento);
        }
    }

    @Override
    public List<Lancamento> listar() {
        return List.copyOf(lancamentos);
    }
}
