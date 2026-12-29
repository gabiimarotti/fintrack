package br.com.fintrack.api;

import br.com.fintrack.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class LancamentoJdbc {
    private final JdbcTemplate jdbc;

    LancamentoJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    Conta carregarConta(long id) {
        return jdbc.queryForObject("""
            SELECT nome, saldo_inicial, data_referencia FROM conta
            WHERE id = ? AND ativa = TRUE FOR SHARE
            """, (rs, linha) -> new Conta(rs.getString("nome"), rs.getBigDecimal("saldo_inicial"),
                rs.getObject("data_referencia", LocalDate.class)), id);
    }

    Categoria carregarCategoria(long id) {
        return jdbc.queryForObject("""
            SELECT nome, tipo FROM categoria WHERE id = ? AND ativa = TRUE FOR SHARE
            """, (rs, linha) -> new Categoria(rs.getString("nome"),
                TipoLancamento.valueOf(rs.getString("tipo"))), id);
    }

    LancamentoDto inserir(Lancamento item, long contaId, long categoriaId) {
        var chave = new GeneratedKeyHolder();
        jdbc.update(conexao -> {
            var comando = conexao.prepareStatement("""
                INSERT INTO lancamento (descricao, tipo, valor, vencimento, conta_id, categoria_id)
                VALUES (?, ?, ?, ?, ?, ?)
                """, Statement.RETURN_GENERATED_KEYS);
            comando.setString(1, item.getDescricao());
            comando.setString(2, item.getTipo().name());
            comando.setBigDecimal(3, item.getValor());
            comando.setObject(4, item.getVencimento());
            comando.setLong(5, contaId);
            comando.setLong(6, categoriaId);
            return comando;
        }, chave);
        return jdbc.queryForObject("SELECT * FROM lancamento WHERE id = ?", this::ler, chave.getKey());
    }

    List<LancamentoDto> listar(YearMonth mes) {
        return jdbc.query("""
            SELECT * FROM lancamento WHERE vencimento >= ? AND vencimento <= ?
            ORDER BY vencimento, id
            """, this::ler, mes.atDay(1), mes.atEndOfMonth());
    }

    private LancamentoDto ler(ResultSet rs, int linha) throws SQLException {
        return new LancamentoDto(rs.getLong("id"), rs.getString("descricao"),
            TipoLancamento.valueOf(rs.getString("tipo")), rs.getBigDecimal("valor"),
            rs.getObject("vencimento", LocalDate.class), rs.getLong("conta_id"),
            rs.getLong("categoria_id"), rs.getString("situacao"),
            rs.getObject("data_liquidacao", LocalDate.class));
    }
}
