package br.com.lydero.gestao_api.caixa.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record MovimentoCaixaRequest(
        @NotBlank(message = "Informe o tipo (SANGRIA ou SUPRIMENTO)") String tipo,
        @NotNull(message = "Informe o valor") @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero") BigDecimal valor,
        @NotBlank(message = "Informe o motivo") @Size(max = 150, message = "Motivo com no maximo 150 caracteres") String motivo) {
}
