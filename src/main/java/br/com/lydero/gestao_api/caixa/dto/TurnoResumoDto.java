package br.com.lydero.gestao_api.caixa.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TurnoResumoDto(
        Long id,
        String operadorNome,
        String status,
        LocalDateTime abertoEm,
        LocalDateTime fechadoEm,
        BigDecimal valorEsperado,
        BigDecimal valorContado,
        BigDecimal diferenca) {
}
