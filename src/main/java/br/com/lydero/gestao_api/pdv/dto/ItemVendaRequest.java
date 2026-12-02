package br.com.lydero.gestao_api.pdv.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Um item do carrinho. precoUnitario so pode diferir do preco do cadastro para quem tem
 * a permissao PDV:EDITAR. descontoTipo: VALOR (R$ total do item) ou PERCENTUAL.
 */
public record ItemVendaRequest(
        @NotNull(message = "Informe o produto") Long produtoId,
        @NotNull(message = "Informe a quantidade")
        @DecimalMin(value = "0.001", message = "A quantidade deve ser maior que zero")
        BigDecimal quantidade,
        @DecimalMin(value = "0", message = "O preco nao pode ser negativo") BigDecimal precoUnitario,
        String descontoTipo,
        @DecimalMin(value = "0", message = "O desconto nao pode ser negativo") BigDecimal descontoValor) {
}
