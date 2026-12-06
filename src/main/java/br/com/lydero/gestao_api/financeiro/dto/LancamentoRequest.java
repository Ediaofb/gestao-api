package br.com.lydero.gestao_api.financeiro.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * tipo: RECEBER ou PAGAR. repeticoes (so na criacao): 1 = lancamento unico; N = repete todo mes por N meses
 * (cada mes vira um lancamento, ligados como "recorrentes").
 */
public record LancamentoRequest(
        @NotBlank(message = "Informe o tipo (RECEBER ou PAGAR)") String tipo,
        @NotBlank(message = "Informe a descricao") @Size(max = 150, message = "Descricao com no maximo 150 caracteres") String descricao,
        @Size(max = 80, message = "Categoria com no maximo 80 caracteres") String categoria,
        @NotNull(message = "Informe o valor") @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero") BigDecimal valor,
        @NotNull(message = "Informe o vencimento") LocalDate vencimento,
        Long clienteId,
        @Size(max = 150, message = "Favorecido com no maximo 150 caracteres") String favorecido,
        @Size(max = 500, message = "Observacao com no maximo 500 caracteres") String observacao,
        Integer repeticoes) {
}
