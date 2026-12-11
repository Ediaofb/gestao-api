package br.com.lydero.gestao_api.caixa.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record AbrirCaixaRequest(
        @NotNull(message = "Informe o troco inicial (pode ser zero)") @DecimalMin(value = "0", message = "O troco inicial nao pode ser negativo") BigDecimal valorAbertura) {
}
