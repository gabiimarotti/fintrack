package br.com.fintrack;

import java.util.List;

public interface LancamentoRepository {
    void salvar(Lancamento lancamento);

    List<Lancamento> listar();
}
