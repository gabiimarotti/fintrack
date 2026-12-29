package br.com.fintrack.api;

import br.com.fintrack.Lancamento;
import java.time.YearMonth;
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
        return dados.inserir(item, novo.contaId(), novo.categoriaId());
    }

    List<LancamentoDto> listar(YearMonth mes) {
        if (mes.getYear() < 1000 || mes.getYear() > 9999) {
            throw new IllegalArgumentException("Ano fora do intervalo do MySQL.");
        }
        return dados.listar(mes);
    }
}
