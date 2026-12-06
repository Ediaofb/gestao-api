package br.com.lydero.gestao_api.financeiro.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Entrada ou saida avulsa no caixa (sem lancamento). tipo: ENTRADA ou SAIDA. */
public record MovimentoAvulsoRequest(
        @NotNull(message = "Informe a conta") Long contaId,
        @NotBlank(message = "Informe o tipo (ENTRADA ou SAIDA)") String tipo,
        @NotNull(message = "Informe o valor") @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero") BigDecimal valor,
        @NotNull(message = "Informe a data") LocalDate data,
        @NotBlank(message = "Informe a descricao") @Size(max = 150, message = "Descricao com no maximo 150 caracteres") String descricao,
        String forma) {
}
