package br.com.lydero.gestao_api.plataforma.dto;

import java.time.LocalDateTime;

public record EmpresaPlataformaDto(
        Long id,
        String razaoSocial,
        String nomeFantasia,
        String documento,
        String segmento,
        boolean ativo,
        LocalDateTime criadoEm,
        long qtdUsuarios,
        String adminEmail) {
}
