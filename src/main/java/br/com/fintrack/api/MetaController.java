package br.com.fintrack.api;

import java.math.BigDecimal;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/metas")
class MetaController {
    private final JdbcTemplate jdbc;

    MetaController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    record DadosMeta(String nome, BigDecimal alvo, BigDecimal atual) {}

    private static DadosMeta validar(DadosMeta entrada) {
        if (entrada == null || entrada.nome() == null || entrada.nome().isBlank()) {
            throw new IllegalArgumentException("Informe o nome da meta.");
        }
        String nome = entrada.nome().trim();
        if (nome.codePointCount(0, nome.length()) > 60) {
            throw new IllegalArgumentException("O nome da meta deve ter até 60 caracteres.");
        }
        BigDecimal alvo = entrada.alvo();
        if (alvo == null || alvo.compareTo(BigDecimal.ZERO) <= 0 || alvo.scale() > 2) {
            throw new IllegalArgumentException("O objetivo deve ser maior que zero com até duas casas decimais.");
        }
        if (alvo.precision() - (long) alvo.scale() > 13) {
            throw new IllegalArgumentException("Objetivo acima do limite permitido.");
        }
        BigDecimal atual = entrada.atual() == null ? BigDecimal.ZERO : entrada.atual();
        if (atual.compareTo(BigDecimal.ZERO) < 0 || atual.scale() > 2) {
            throw new IllegalArgumentException("O valor guardado não pode ser negativo e aceita até duas casas decimais.");
        }
        if (atual.precision() - (long) atual.scale() > 13) {
            throw new IllegalArgumentException("Valor guardado acima do limite permitido.");
        }
        return new DadosMeta(nome, alvo, atual);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> criar(@RequestBody DadosMeta entrada) {
        var meta = validar(entrada);
        var chave = new GeneratedKeyHolder();
        jdbc.update(conexao -> {
            var cmd = conexao.prepareStatement("""
                INSERT INTO meta (nome, alvo, atual)
                VALUES (?, ?, ?)
                """, new String[]{"id"});
            cmd.setString(1, meta.nome());
            cmd.setBigDecimal(2, meta.alvo());
            cmd.setBigDecimal(3, meta.atual());
            return cmd;
        }, chave);
        return jdbc.queryForMap("SELECT id, nome, alvo, atual FROM meta WHERE id = ?", chave.getKey());
    }

    @PutMapping("/{id}")
    Map<String, Object> editar(@PathVariable("id") long id, @RequestBody DadosMeta entrada) {
        var meta = validar(entrada);
        int atualizadas = jdbc.update(
            "UPDATE meta SET nome = ?, alvo = ?, atual = ? WHERE id = ?",
            meta.nome(), meta.alvo(), meta.atual(), id);
        if (atualizadas == 0) {
            throw new NoSuchElementException("Meta inexistente.");
        }
        return jdbc.queryForMap("SELECT id, nome, alvo, atual FROM meta WHERE id = ?", id);
    }

    @DeleteMapping("/{id}")
    Map<String, Object> remover(@PathVariable("id") long id) {
        int removidas = jdbc.update("DELETE FROM meta WHERE id = ?", id);
        if (removidas == 0) {
            throw new NoSuchElementException("Meta inexistente.");
        }
        return Map.of("id", id, "removida", true);
    }
}
