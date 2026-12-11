package br.com.lydero.gestao_api.caixa.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record FecharCaixaRequest(
        @NotNull(message = "Informe o valor contado em dinheiro") @DecimalMin(value = "0", message = "O valor contado nao pode ser negativo") BigDecimal valorContado,
        @Size(max = 255, message = "Observacao com no maximo 255 caracteres") String observacao) {
}
