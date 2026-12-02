package br.com.lydero.gestao_api.pdv.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Linha da lista de vendas. */
public record VendaResumoDto(
        Long id,
        Long numero,
        String status,
        /** UTC. */
        LocalDateTime criadoEm,
        String clienteNome,
        String vendedorNome,
        BigDecimal total,
        List<String> formas) {
}
