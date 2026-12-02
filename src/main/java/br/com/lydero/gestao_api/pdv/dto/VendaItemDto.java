package br.com.lydero.gestao_api.pdv.dto;

import java.math.BigDecimal;

public record VendaItemDto(
        Long produtoId,
        String tipo,
        String codigo,
        String nome,
        String unidade,
        BigDecimal quantidade,
        BigDecimal precoTabela,
        BigDecimal precoUnitario,
        BigDecimal desconto,
        BigDecimal total) {
}
