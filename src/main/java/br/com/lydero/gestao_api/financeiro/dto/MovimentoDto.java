package br.com.lydero.gestao_api.financeiro.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record MovimentoDto(
        Long id,
        Long contaId,
        String contaNome,
        String tipo,
        BigDecimal valor,
        LocalDate data,
        String descricao,
        String forma,
        Long lancamentoId,
        Long vendaId,
        String usuarioNome,
        boolean estornado,
        /** UTC. */
        LocalDateTime criadoEm) {
}
