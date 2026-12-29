package br.com.fintrack;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

public class CalendarioMensalTest {
    public static void main(String[] args) {
        conferirDia("2024-02", 31, 29);
        conferirDia("2025-02", 31, 28);
        conferirDia("2025-03", 31, 31);
        conferirDia("2025-04", 31, 30);
        conferirDia("2026-11", null, 6);
        conferirDia("2026-11", null, 7, "2026-11-03");
        conferirDia("2026-11", null, 9, "2026-11-03", "2026-11-07");
        conferirDia("2026-11", null, 6, "2026-11-01");

        var inicio = LocalDate.of(2024, 1, 31);
        var parcelas = CalendarioMensal.dividir(new BigDecimal("100.00"), 3, inicio);
        if (!parcelas.get(0).valor().equals(new BigDecimal("33.34"))
                || !parcelas.get(2).vencimento().equals(inicio.plusMonths(2))
                || !parcelas.stream().map(CalendarioMensal.Parcela::valor)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).equals(new BigDecimal("100.00"))) {
            throw new AssertionError("Divisão ou vencimento incorreto");
        }
        try {
            CalendarioMensal.dividir(new BigDecimal("0.02"), 3, inicio);
            throw new AssertionError("Parcela com valor zero");
        } catch (IllegalArgumentException esperado) {
            System.out.println("Testes de calendário e parcelas passaram.");
        }
    }

    private static void conferirDia(String mes, Integer dia, int esperado, String... feriados) {
        var datas = new java.util.HashSet<LocalDate>();
        for (String data : feriados) datas.add(LocalDate.parse(data));
        YearMonth periodo = YearMonth.parse(mes);
        if (!CalendarioMensal.vencimento(periodo, dia, datas).equals(periodo.atDay(esperado))) {
            throw new AssertionError("Vencimento incorreto em " + mes);
        }
    }
}
