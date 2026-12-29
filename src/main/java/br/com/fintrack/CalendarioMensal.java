package br.com.fintrack;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

public final class CalendarioMensal {
    private CalendarioMensal() {}

    public static LocalDate vencimento(YearMonth mes, Integer dia, Set<LocalDate> feriados) {
        if (dia != null) {
            if (dia < 1 || dia > 31) throw new IllegalArgumentException("Informe um dia de 1 a 31.");
            return mes.atDay(Math.min(dia, mes.lengthOfMonth()));
        }
        int uteis = 0;
        for (int i = 1; i <= mes.lengthOfMonth(); i++) {
            LocalDate data = mes.atDay(i);
            if (data.getDayOfWeek() != DayOfWeek.SUNDAY && !feriados.contains(data) && ++uteis == 5) {
                return data;
            }
        }
        throw new IllegalArgumentException("Confira os feriados. O mês tem menos de cinco dias úteis.");
    }

    public record Parcela(int numero, BigDecimal valor, LocalDate vencimento) {}

    public static List<Parcela> dividir(BigDecimal total, int quantidade, LocalDate inicio) {
        if (total == null || total.signum() <= 0 || total.scale() > 2 ||
                total.precision() - (long) total.scale() > 13 || inicio == null ||
                inicio.getYear() < 1000 || quantidade < 1 || inicio.plusMonths(quantidade - 1L).getYear() > 9999) {
            throw new IllegalArgumentException("Confira o valor integral, a quantidade e o primeiro vencimento.");
        }
        long centavos = total.movePointRight(2).longValueExact();
        if (centavos < quantidade) throw new IllegalArgumentException("Cada parcela deve ter ao menos um centavo.");
        long base = centavos / quantidade;
        long resto = centavos % quantidade;
        return IntStream.range(0, quantidade).mapToObj(i -> new Parcela(i + 1,
            BigDecimal.valueOf(base + (i < resto ? 1 : 0), 2), inicio.plusMonths(i))).toList();
    }
}
