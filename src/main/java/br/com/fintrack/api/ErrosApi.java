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

@RestControllerAdvice
class ErrosApi {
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
