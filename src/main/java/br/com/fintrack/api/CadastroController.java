package br.com.fintrack.api;

import br.com.fintrack.Categoria;
import br.com.fintrack.Conta;
import br.com.fintrack.TipoLancamento;
import java.math.BigDecimal;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class CadastroController {
    private final JdbcTemplate jdbc;

    CadastroController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    record NovaConta(String nome, BigDecimal saldoInicial, LocalDate dataReferencia) {}
    record NovaCategoria(String nome, TipoLancamento tipo) {}

    @PostMapping("/contas")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> criarConta(@RequestBody NovaConta entrada) {
        var conta = new Conta(entrada.nome(), entrada.saldoInicial(), entrada.dataReferencia());
        if (conta.getNome().codePointCount(0, conta.getNome().length()) > 100) {
            throw new IllegalArgumentException("O nome da conta deve ter até 100 caracteres.");
        }
        if (conta.getSaldoInicial().precision() - (long) conta.getSaldoInicial().scale() > 13) {
            throw new IllegalArgumentException("Saldo inicial acima do limite permitido.");
        }
        if (conta.getDataReferencia().getYear() < 1000 || conta.getDataReferencia().getYear() > 9999) {
            throw new IllegalArgumentException("Ano fora do intervalo permitido.");
        }
        var chave = new GeneratedKeyHolder();
        jdbc.update(conexao -> {
            var cmd = conexao.prepareStatement("""
                INSERT INTO conta (nome, saldo_inicial, data_referencia)
                VALUES (?, ?, ?)
                """, new String[]{"id"});
            cmd.setString(1, conta.getNome());
            cmd.setBigDecimal(2, conta.getSaldoInicial());
            cmd.setObject(3, conta.getDataReferencia());
            return cmd;
        }, chave);
        return jdbc.queryForMap(
            "SELECT id, nome, saldo_inicial, data_referencia, ativa FROM conta WHERE id = ?",
            chave.getKey());
    }

    @DeleteMapping("/contas/{id}")
    Map<String, Object> arquivarConta(@PathVariable("id") long id) {
        int atualizadas = jdbc.update("UPDATE conta SET ativa = FALSE WHERE id = ? AND ativa", id);
        if (atualizadas == 0) {
            throw new NoSuchElementException("Conta inexistente ou já arquivada.");
        }
        return Map.of("id", id, "ativa", false);
    }

    @PostMapping("/categorias")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> criarCategoria(@RequestBody NovaCategoria entrada) {
        var categoria = new Categoria(entrada.nome(), entrada.tipo());
        if (categoria.getNome().codePointCount(0, categoria.getNome().length()) > 100) {
            throw new IllegalArgumentException("O nome da categoria deve ter até 100 caracteres.");
        }
        var chave = new GeneratedKeyHolder();
        jdbc.update(conexao -> {
            var cmd = conexao.prepareStatement("""
                INSERT INTO categoria (nome, tipo)
                VALUES (?, ?)
                """, new String[]{"id"});
            cmd.setString(1, categoria.getNome());
            cmd.setString(2, categoria.getTipo().name());
            return cmd;
        }, chave);
        return jdbc.queryForMap(
            "SELECT id, nome, tipo, ativa FROM categoria WHERE id = ?",
            chave.getKey());
    }

    @DeleteMapping("/categorias/{id}")
    Map<String, Object> arquivarCategoria(@PathVariable("id") long id) {
        int atualizadas = jdbc.update("UPDATE categoria SET ativa = FALSE WHERE id = ? AND ativa", id);
        if (atualizadas == 0) {
            throw new NoSuchElementException("Categoria inexistente ou já arquivada.");
        }
        return Map.of("id", id, "ativa", false);
    }
}
