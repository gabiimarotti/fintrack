package br.com.fintrack.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PainelController {
    private final JdbcTemplate jdbc;

    PainelController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    record Painel(BigDecimal saldo, List<Map<String, Object>> contas,
                  List<Map<String, Object>> categorias, List<Map<String, Object>> totais) {}

    @GetMapping("/api/dashboard")
    @Transactional(readOnly = true)
    public Painel consultar(@RequestParam("mes") YearMonth mes) {
        LocalDate hoje = LocalDate.now();
        BigDecimal saldo = jdbc.queryForObject("""
            SELECT COALESCE(SUM(c.saldo_inicial + COALESCE((
                SELECT SUM(IF(l.tipo = 'RECEITA', l.valor, -l.valor))
                FROM lancamento l WHERE l.conta_id = c.id AND l.situacao = 'QUITADO'
                AND l.data_liquidacao BETWEEN c.data_referencia AND ?
            ), 0)), 0) FROM conta c WHERE c.ativa AND c.data_referencia <= ?
            """, BigDecimal.class, hoje, hoje);
        var contas = jdbc.queryForList("SELECT id, nome, ativa FROM conta ORDER BY nome, id");
        var categorias = jdbc.queryForList("SELECT id, nome, tipo, ativa FROM categoria ORDER BY nome, id");
        var totais = jdbc.queryForList("""
            SELECT tipo, categoria_id, SUM(valor) AS total FROM lancamento
            WHERE situacao = 'QUITADO' AND data_liquidacao BETWEEN ? AND ?
            GROUP BY tipo, categoria_id ORDER BY total DESC, categoria_id
            """, mes.atDay(1), mes.atEndOfMonth());
        return new Painel(saldo, contas, categorias, totais);
    }
}
