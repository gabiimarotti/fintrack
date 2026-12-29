package br.com.fintrack.api;

import br.com.fintrack.CalendarioMensal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class RecorrenciaController {
    private static final Logger LOG = LoggerFactory.getLogger(RecorrenciaController.class);
    private final RecorrenciaService service;
    private final JdbcTemplate jdbc;

    RecorrenciaController(RecorrenciaService service, JdbcTemplate jdbc) {
        this.service = service;
        this.jdbc = jdbc;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "0 0 0 * * *")
    public void verificar() {
        try {
            int total = 0;
            for (String id : service.ativas()) {
                try {
                    total += service.recuperar(id, YearMonth.now());
                } catch (RuntimeException erro) {
                    LOG.error("Falha na geração mensal ({})", erro.getClass().getSimpleName());
                }
            }
            LOG.info("Lançamentos mensais gerados: {}", total);
        } catch (RuntimeException erro) {
            LOG.error("Confira a conexão e a instalação das tabelas de recorrência ({})", erro.getClass().getSimpleName());
        }
    }

    @PostMapping("/recorrencias")
    int criar(@RequestBody RecorrenciaService.Regra regra) {
        return service.criar(regra);
    }

    @GetMapping("/recorrencias")
    List<Map<String,Object>> listar() {
        return jdbc.queryForList("SELECT id, descricao, valor, inicio, fim, dia FROM recorrencia WHERE ativa ORDER BY descricao");
    }

    @DeleteMapping("/recorrencias/{id}")
    int encerrar(@PathVariable("id") UUID id) {
        return jdbc.update("UPDATE recorrencia SET ativa = FALSE WHERE id = ? AND ativa", id.toString());
    }

    @GetMapping("/feriados")
    List<LocalDate> feriados() {
        return jdbc.queryForList("SELECT data_local FROM feriado ORDER BY data_local", LocalDate.class);
    }

    @PutMapping("/feriados/{data}")
    int adicionar(@PathVariable("data") LocalDate data) {
        try {
            return jdbc.update("INSERT INTO feriado (data_local) VALUES (?)", data);
        } catch (DuplicateKeyException existente) {
            return 0;
        }
    }

    @DeleteMapping("/feriados/{data}")
    int remover(@PathVariable("data") LocalDate data) {
        return jdbc.update("DELETE FROM feriado WHERE data_local = ?", data);
    }

    @PostMapping("/contratos/previa")
    List<CalendarioMensal.Parcela> previa(@RequestBody RecorrenciaService.Contrato contrato) {
        return CalendarioMensal.dividir(contrato.valor(), contrato.quantidade(), contrato.vencimento());
    }

    @PostMapping("/contratos")
    int parcelar(@RequestBody RecorrenciaService.Contrato contrato) {
        return service.parcelar(contrato);
    }

    @ExceptionHandler(DuplicateKeyException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String,String> duplicado() {
        return Map.of("erro", "Cadastro já processado. Confira o extrato.");
    }
}
