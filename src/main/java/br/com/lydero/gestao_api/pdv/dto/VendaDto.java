package br.com.lydero.gestao_api.pdv.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record VendaDto(
        Long id,
        Long numero,
        String status,
        /** UTC. */
        LocalDateTime criadoEm,
        Long clienteId,
        String clienteNome,
        String vendedorNome,
        BigDecimal subtotal,
        BigDecimal desconto,
        BigDecimal total,
        BigDecimal troco,
        String observacao,
        List<VendaItemDto> itens,
        List<VendaPagamentoDto> pagamentos,
        LocalDateTime canceladaEm,
        String canceladaPorNome,
        String motivoCancelamento) {
}
