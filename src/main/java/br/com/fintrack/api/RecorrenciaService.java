package br.com.fintrack.api;

import br.com.fintrack.CalendarioMensal;
import br.com.fintrack.TipoLancamento;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class RecorrenciaService {
    private final JdbcTemplate jdbc;
    private final LancamentoService lancamentos;

    RecorrenciaService(JdbcTemplate jdbc, LancamentoService lancamentos) {
        this.jdbc = jdbc;
        this.lancamentos = lancamentos;
    }

    record Regra(UUID id, String descricao, TipoLancamento tipo, BigDecimal valor, Long contaId,
                 Long categoriaId, YearMonth inicio, YearMonth fim, Integer dia) {}

    record Contrato(UUID id, String descricao, BigDecimal valor, Long contaId, Long categoriaId,
                    LocalDate vencimento, int quantidade) {}

    private Set<LocalDate> feriados() {
        return new HashSet<>(jdbc.queryForList("SELECT data_local FROM feriado", LocalDate.class));
    }

    @Transactional
    public int criar(Regra regra) {
        if (regra.id() == null || regra.inicio() == null || regra.inicio().getYear() < 1000 ||
            regra.inicio().getYear() > 9999 || regra.fim() != null &&
            (regra.fim().isBefore(regra.inicio()) || regra.fim().getYear() > 9999)) {
            throw new IllegalArgumentException("Confira o início e o fim da recorrência.");
        }
        if (regra.dia() == null && regra.tipo() != TipoLancamento.RECEITA) {
            throw new IllegalArgumentException("Informe o dia do vencimento da despesa.");
        }
        var calendario = feriados();
        var data = CalendarioMensal.vencimento(regra.inicio(), regra.dia(), calendario);
        var item = lancamentos.validar(new LancamentoDto.Novo(regra.descricao(), regra.tipo(),
            regra.valor(), data, regra.contaId(), regra.categoriaId()));
        jdbc.update("""
            INSERT INTO recorrencia (id, descricao, tipo, valor, conta_id, categoria_id, inicio, fim, dia)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """, regra.id().toString(), item.getDescricao(), regra.tipo().name(), regra.valor(),
            regra.contaId(), regra.categoriaId(), regra.inicio().atDay(1),
            regra.fim() == null ? null : regra.fim().atDay(1), regra.dia());
        return gerar(regra.id().toString(), YearMonth.now(), calendario);
    }

    List<String> ativas() {
        return jdbc.queryForList("SELECT id FROM recorrencia WHERE ativa ORDER BY id", String.class);
    }

    @Transactional
    public int recuperar(String id, YearMonth limite) {
        return gerar(id, limite, feriados());
    }

    private int gerar(String id, YearMonth limite, Set<LocalDate> calendario) {
        var regras = jdbc.query("""
            SELECT r.* FROM recorrencia r
            JOIN conta c ON c.id = r.conta_id JOIN categoria k ON k.id = r.categoria_id
            WHERE r.id = ? AND r.ativa AND c.ativa AND k.ativa FOR UPDATE OF r FOR SHARE OF c, k
            """, (rs, n) -> {
                LocalDate fim = rs.getObject("fim", LocalDate.class);
                return new Regra(UUID.fromString(id), rs.getString("descricao"),
                    TipoLancamento.valueOf(rs.getString("tipo")), rs.getBigDecimal("valor"),
                    rs.getLong("conta_id"), rs.getLong("categoria_id"),
                    YearMonth.from(rs.getObject("inicio", LocalDate.class)),
                    fim == null ? null : YearMonth.from(fim), rs.getObject("dia", Integer.class));
            }, id);
        if (regras.isEmpty()) return 0;
        var regra = regras.get(0);
        var existentes = new HashSet<>(jdbc.queryForList(
            "SELECT mes_referencia FROM lancamento WHERE recorrencia_id = ? FOR SHARE", LocalDate.class, id));
        int criados = 0;
        for (YearMonth mes = regra.inicio(); !mes.isAfter(limite) &&
                (regra.fim() == null || !mes.isAfter(regra.fim())); mes = mes.plusMonths(1)) {
            if (existentes.contains(mes.atDay(1))) continue;
            LocalDate data = CalendarioMensal.vencimento(mes, regra.dia(), calendario);
            criados += jdbc.update("""
                INSERT INTO lancamento (descricao, tipo, valor, conta_id, categoria_id,
                    vencimento, recorrencia_id, mes_referencia) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, regra.descricao(), regra.tipo().name(), regra.valor(), regra.contaId(),
                regra.categoriaId(), data, id, mes.atDay(1));
        }
        return criados;
    }

    @Transactional
    public int parcelar(Contrato contrato) {
        var parcelas = CalendarioMensal.dividir(contrato.valor(), contrato.quantidade(), contrato.vencimento());
        if (contrato.id() == null || contrato.descricao() == null || contrato.descricao().isBlank()) {
            throw new IllegalArgumentException("Informe a descrição e o identificador do contrato.");
        }
        String nome = contrato.descricao().trim();
        String sufixo = " de " + contrato.quantidade();
        lancamentos.validar(new LancamentoDto.Novo(nome + " " + contrato.quantidade() + sufixo,
            TipoLancamento.DESPESA, contrato.valor(), contrato.vencimento(), contrato.contaId(), contrato.categoriaId()));
        String id = contrato.id().toString();
        jdbc.update("""
            INSERT INTO contrato (id, descricao, total, quantidade, primeiro_vencimento) VALUES (?, ?, ?, ?, ?)
            """, id, nome, contrato.valor(), contrato.quantidade(), contrato.vencimento());
        jdbc.batchUpdate("""
            INSERT INTO lancamento (descricao, tipo, valor, conta_id, categoria_id, vencimento, contrato_id, parcela)
            VALUES (?, 'DESPESA', ?, ?, ?, ?, ?, ?)
            """, parcelas, 100, (ps, parcela) -> {
                ps.setString(1, nome + " " + parcela.numero() + sufixo);
                ps.setBigDecimal(2, parcela.valor());
                ps.setLong(3, contrato.contaId());
                ps.setLong(4, contrato.categoriaId());
                ps.setObject(5, parcela.vencimento());
                ps.setString(6, id);
                ps.setInt(7, parcela.numero());
            });
        return parcelas.size();
    }
}
