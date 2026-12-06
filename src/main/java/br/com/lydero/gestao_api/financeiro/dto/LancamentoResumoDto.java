package br.com.lydero.gestao_api.financeiro.dto;

import java.math.BigDecimal;

/**
 * Paineis das telas de contas a pagar / a receber (so lancamentos em aberto, exceto baixadoNoMes).
 * vencido = saldo em aberto com vencimento antes de hoje; vence7/vence30 = de hoje ate 7/30 dias a frente;
 * totalAberto = tudo que falta (vencido + a vencer).
 */
public record LancamentoResumoDto(
        BigDecimal vencido,
        long qtdVencidos,
        BigDecimal vence7,
        BigDecimal vence30,
        BigDecimal totalAberto,
        /** Recebido (ou pago) neste mes. */
        BigDecimal baixadoNoMes) {
}
