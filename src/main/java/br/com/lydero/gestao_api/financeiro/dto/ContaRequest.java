package br.com.lydero.gestao_api.financeiro.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** tipo: CAIXA, BANCO ou OUTRA. ativo so vale na edicao. */
public record ContaRequest(
        @NotBlank(message = "Informe o nome da conta") @Size(max = 80, message = "Nome com no maximo 80 caracteres") String nome,
        String tipo,
        BigDecimal saldoInicial,
        Boolean ativo) {
}
