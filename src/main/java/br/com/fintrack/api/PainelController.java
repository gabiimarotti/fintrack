package br.com.fintrack.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.ArrayList;
import br.com.fintrack.TipoLancamento;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PainelController {
    private final JdbcTemplate jdbc;

    private final LancamentoJdbc lancamentos;

    PainelController(JdbcTemplate jdbc, LancamentoJdbc lancamentos) {
        this.lancamentos = lancamentos;
        this.jdbc = jdbc;
    }

    record Painel(BigDecimal saldo, List<Map<String, Object>> contas,
                  List<Map<String, Object>> categorias, List<Map<String, Object>> totais,
                  List<LancamentoDto> extrato, Map<String, Indicador> indicadores,
                  List<String> recorrenciasFaltantes, LocalDate hoje,
                  List<Map<String, Object>> metas) {}

    record Indicador(BigDecimal valor, List<LancamentoDto> itens) {
        static Indicador somar(List<LancamentoDto> itens) {
            return new Indicador(itens.stream().map(LancamentoDto::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add), itens);
        }
    }

    static Map<String, Indicador> resumir(List<LancamentoDto> movimentos, YearMonth mes, LocalDate hoje) {
        var grupos = new java.util.LinkedHashMap<String, List<LancamentoDto>>();
        for (String chave : List.of("recebido", "pago", "aReceber", "aPagar",
                "anterioresReceber", "anterioresPagar", "receberAtrasado", "pagarAtrasado",
                "realizado", "previsto")) {
            grupos.put(chave, new ArrayList<>());
        }
        for (var item : movimentos) {
            boolean receita = item.tipo() == TipoLancamento.RECEITA;
            if (item.situacao().equals("QUITADO")) {
                grupos.get(receita ? "recebido" : "pago").add(item);
                grupos.get("realizado").add(item);
            } else {
                boolean anterior = item.vencimento().isBefore(mes.atDay(1));
                if (item.vencimento().isBefore(hoje)) {
                    grupos.get(receita ? "receberAtrasado" : "pagarAtrasado").add(item);
                }
                if (anterior) {
                    grupos.get(receita ? "anterioresReceber" : "anterioresPagar").add(item);
                    continue;
                }
                grupos.get(receita ? "aReceber" : "aPagar").add(item);
            }
            grupos.get("previsto").add(item);
        }
        var resultado = new java.util.LinkedHashMap<String, Indicador>();
        grupos.forEach((chave, itens) -> resultado.put(chave, Indicador.somar(itens)));
        BigDecimal realizado = resultado.get("recebido").valor().subtract(resultado.get("pago").valor());
        BigDecimal previsto = realizado.add(resultado.get("aReceber").valor())
            .subtract(resultado.get("aPagar").valor());
        resultado.put("realizado", new Indicador(realizado, grupos.get("realizado")));
        resultado.put("previsto", new Indicador(previsto, grupos.get("previsto")));
        return resultado;
    }

    @GetMapping("/api/dashboard")
    @Transactional(readOnly = true)
    public Painel consultar(@RequestParam("mes") YearMonth mes) {
        if (mes.getYear() < 1000 || mes.getYear() > 9999) {
            throw new IllegalArgumentException("Ano fora do intervalo permitido.");
        }
        LocalDate hoje = LocalDate.now();
        BigDecimal saldo = jdbc.queryForObject("""
            SELECT COALESCE(SUM(c.saldo_inicial + COALESCE((
                SELECT SUM(CASE WHEN l.tipo = 'RECEITA' THEN l.valor ELSE -l.valor END)
                FROM lancamento l WHERE l.conta_id = c.id AND l.situacao = 'QUITADO'
                AND l.data_liquidacao BETWEEN c.data_referencia AND ?
            ), 0)), 0) FROM conta c WHERE c.ativa AND c.data_referencia <= ?
            """, BigDecimal.class, hoje, hoje);
        var contas = jdbc.queryForList("SELECT id, nome, saldo_inicial, data_referencia, ativa FROM conta ORDER BY nome, id");
        var categorias = jdbc.queryForList("SELECT id, nome, tipo, ativa FROM categoria ORDER BY nome, id");
        var totais = jdbc.queryForList("""
            SELECT tipo, categoria_id, SUM(valor) AS total FROM lancamento
            WHERE situacao = 'QUITADO' AND data_liquidacao BETWEEN ? AND ?
            GROUP BY tipo, categoria_id ORDER BY total DESC, categoria_id
            """, mes.atDay(1), mes.atEndOfMonth());
        var faltantes = jdbc.queryForList("""
            SELECT r.descricao FROM recorrencia r
            WHERE r.ativa AND r.inicio <= ? AND (r.fim IS NULL OR r.fim >= ?)
              AND NOT EXISTS (SELECT 1 FROM lancamento l
                  WHERE l.recorrencia_id = r.id AND l.mes_referencia = ?)
            ORDER BY r.descricao, r.id
            """, String.class, mes.atDay(1), mes.atDay(1), mes.atDay(1));
        var metas = jdbc.queryForList("SELECT id, nome, alvo, atual FROM meta ORDER BY id");
        return new Painel(saldo, contas, categorias, totais, lancamentos.listar(mes),
            resumir(lancamentos.movimentos(mes), mes, hoje), faltantes, hoje, metas);
    }
}
