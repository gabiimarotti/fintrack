package br.com.fintrack;

import java.time.LocalDate;

public enum SituacaoLancamento {
    PENDENTE, QUITADO, CANCELADO;

    public void exigirPendente() {
        if (this != PENDENTE) {
            throw new IllegalStateException("Somente lançamentos pendentes permitem esta ação.");
        }
    }

    public SituacaoLancamento quitar(LocalDate data, LocalDate referencia) {
        exigirPendente();
        if (data == null || data.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Informe uma data de liquidação até hoje.");
        }
        if (referencia != null && data.isBefore(referencia)) {
            throw new IllegalArgumentException("A liquidação deve ser a partir da referência da conta.");
        }
        return QUITADO;
    }

    public SituacaoLancamento reverter() {
        if (this != QUITADO) {
            throw new IllegalStateException("Somente lançamentos quitados permitem reversão.");
        }
        return PENDENTE;
    }

    public SituacaoLancamento cancelar() {
        exigirPendente();
        return CANCELADO;
    }
}
