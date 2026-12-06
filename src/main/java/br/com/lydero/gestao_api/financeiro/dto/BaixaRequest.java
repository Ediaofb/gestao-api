package br.com.lydero.gestao_api.financeiro.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Registro de um recebimento/pagamento (total ou parcial) de um lancamento. */
public record BaixaRequest(
        @NotNull(message = "Informe a conta") Long contaId,
        @NotNull(message = "Informe o valor") @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero") BigDecimal valor,
        @NotNull(message = "Informe a data") LocalDate data,
        String forma) {
}
