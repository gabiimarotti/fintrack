package br.com.fintrack.api;

import br.com.fintrack.Lancamento;
import java.time.YearMonth;
import java.time.LocalDate;
import br.com.fintrack.SituacaoLancamento;
import org.springframework.dao.EmptyResultDataAccessException;
import java.util.NoSuchElementException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class LancamentoService {
    private final LancamentoJdbc dados;

    LancamentoService(LancamentoJdbc dados) {
        this.dados = dados;
    }

    @Transactional
    public LancamentoDto criar(LancamentoDto.Novo novo) {
        return dados.inserir(validar(novo), novo.contaId(), novo.categoriaId());
    }

    private Lancamento validar(LancamentoDto.Novo novo) {
        if (novo.contaId() == null || novo.categoriaId() == null) {
            throw new IllegalArgumentException("Informe contaId e categoriaId.");
        }
        var item = new Lancamento(novo.descricao(), novo.tipo(), novo.valor(), novo.vencimento(),
            dados.carregarConta(novo.contaId()), dados.carregarCategoria(novo.categoriaId()));
        String descricao = item.getDescricao();
        if (descricao.codePointCount(0, descricao.length()) > 255) {
            throw new IllegalArgumentException("A descrição deve ter até 255 caracteres.");
        }
        if (item.getValor().precision() - (long) item.getValor().scale() > 13) {
            throw new IllegalArgumentException("Valor acima do limite da conta.");
        }
        if (item.getVencimento().getYear() > 9999) {
            throw new IllegalArgumentException("Ano fora do intervalo do MySQL.");
        }
        return item;
    }

    private LancamentoDto carregar(long id) {
        try {
            return dados.bloquear(id);
        } catch (EmptyResultDataAccessException erro) {
            throw new NoSuchElementException("Lançamento não encontrado.");
        }
    }

    @Transactional
    public LancamentoDto editar(long id, LancamentoDto.Novo novo) {
        SituacaoLancamento.valueOf(carregar(id).situacao()).exigirPendente();
        return dados.editar(id, validar(novo), novo.contaId(), novo.categoriaId());
    }

    @Transactional
    public LancamentoDto quitar(long id, LocalDate data) {
        var item = carregar(id);
        var atual = SituacaoLancamento.valueOf(item.situacao());
        return dados.atualizarSituacao(id, atual.quitar(data, dados.referencia(item.contaId())), data);
    }

    @Transactional
    public LancamentoDto reverter(long id) {
        var atual = SituacaoLancamento.valueOf(carregar(id).situacao());
        return dados.atualizarSituacao(id, atual.reverter(), null);
    }

    @Transactional
    public LancamentoDto cancelar(long id) {
        var atual = SituacaoLancamento.valueOf(carregar(id).situacao());
        return dados.atualizarSituacao(id, atual.cancelar(), null);
    }

    List<LancamentoDto> listar(YearMonth mes) {
        if (mes.getYear() < 1000 || mes.getYear() > 9999) {
            throw new IllegalArgumentException("Ano fora do intervalo do MySQL.");
        }
        return dados.listar(mes);
    }
}
