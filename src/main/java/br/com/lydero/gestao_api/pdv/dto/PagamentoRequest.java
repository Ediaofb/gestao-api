package br.com.lydero.gestao_api.pdv.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** forma: DINHEIRO, PIX, DEBITO, CREDITO ou FIADO. Em dinheiro, informe o valor ENTREGUE (o troco e calculado). */
public record PagamentoRequest(
        @NotBlank(message = "Informe a forma de pagamento") String forma,
        @NotNull(message = "Informe o valor do pagamento")
        @DecimalMin(value = "0.01", message = "O valor do pagamento deve ser maior que zero")
        BigDecimal valor) {
}
