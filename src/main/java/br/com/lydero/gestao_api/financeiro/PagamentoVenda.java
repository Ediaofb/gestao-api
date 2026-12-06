package br.com.lydero.gestao_api.financeiro;

import java.math.BigDecimal;

/** Um pagamento de venda entregue pelo PDV ao Financeiro (valor ja sem o troco). */
public record PagamentoVenda(String forma, BigDecimal valor) {
}
