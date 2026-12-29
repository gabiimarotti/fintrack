package br.com.fintrack.api;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/lancamentos")
class LancamentoController {
    private final LancamentoService service;

    LancamentoController(LancamentoService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    LancamentoDto criar(@RequestBody LancamentoDto.Novo novo) {
        return service.criar(novo);
    }

    record Quitacao(java.time.LocalDate dataLiquidacao) {}

    @PutMapping("/{id}")
    LancamentoDto editar(@PathVariable("id") long id, @RequestBody LancamentoDto.Novo novo) {
        return service.editar(id, novo);
    }

    @PostMapping("/{id}/quitacao")
    LancamentoDto quitar(@PathVariable("id") long id, @RequestBody Quitacao dados) {
        return service.quitar(id, dados.dataLiquidacao());
    }

    @DeleteMapping("/{id}/quitacao")
    LancamentoDto reverter(@PathVariable("id") long id) {
        return service.reverter(id);
    }

    @PostMapping("/{id}/cancelamento")
    LancamentoDto cancelar(@PathVariable("id") long id) {
        return service.cancelar(id);
    }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String, String> conflito(IllegalStateException erro) {
        return Map.of("erro", erro.getMessage());
    }

    @ExceptionHandler(java.util.NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    Map<String, String> ausente(java.util.NoSuchElementException erro) {
        return Map.of("erro", erro.getMessage());
    }

    @GetMapping
    List<LancamentoDto> listar(@RequestParam(name = "mes", defaultValue = "") String mes) {
        return service.listar(YearMonth.parse(mes));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String, String> invalido(IllegalArgumentException erro) {
        return Map.of("erro", erro.getMessage());
    }

    @ExceptionHandler(DateTimeParseException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String, String> mesInvalido() {
        return Map.of("erro", "Informe o mês no formato AAAA-MM.");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String, String> corpoInvalido() {
        return Map.of("erro", "Confira os campos, os tipos e as datas do JSON.");
    }

    @ExceptionHandler(EmptyResultDataAccessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String, String> vinculoInvalido() {
        return Map.of("erro", "Conta ou categoria inexistente ou arquivada.");
    }

    @ExceptionHandler({DataAccessException.class, CannotCreateTransactionException.class})
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    Map<String, String> falhaBanco() {
        return Map.of("erro", "Não foi possível concluir a operação no banco.");
    }
}
