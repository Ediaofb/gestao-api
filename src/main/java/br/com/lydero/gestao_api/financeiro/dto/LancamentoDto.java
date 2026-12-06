package br.com.lydero.gestao_api.financeiro.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record LancamentoDto(
        Long id,
        String tipo,
        String descricao,
        String categoria,
        BigDecimal valor,
        BigDecimal valorPago,
        BigDecimal saldo,
        LocalDate vencimento,
        /** ABERTO, PAGO ou CANCELADO. */
        String status,
        /** Em aberto e com vencimento anterior a hoje. */
        boolean vencida,
        LocalDate quitadoEm,
        Long clienteId,
        String clienteNome,
        String favorecido,
        Long vendaId,
        boolean recorrente,
        Integer parcela,
        Integer totalParcelas,
        String observacao,
        /** Baixas (so no detalhe). */
        List<MovimentoDto> baixas) {
}
