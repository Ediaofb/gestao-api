package br.com.lydero.gestao_api.financeiro.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * entradas/saidas = do periodo pedido; saldoAtual = hoje (conta escolhida ou todas);
 * entradasFuturas/saidasFuturas = contas a receber/pagar em aberto com vencimento de hoje em diante;
 * *Recorrentes = parte delas que vem de lancamentos recorrentes.
 */
public record CaixaDto(
        BigDecimal saldoAtual,
        BigDecimal entradas,
        BigDecimal saidas,
        BigDecimal entradasFuturas,
        BigDecimal saidasFuturas,
        BigDecimal entradasRecorrentes,
        BigDecimal saidasRecorrentes,
        boolean truncado,
        List<MovimentoDto> movimentos) {
}
