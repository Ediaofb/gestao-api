package br.com.lydero.gestao_api.plataforma.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmpresaRequest(
        @NotBlank(message = "Informe a razao social") @Size(max = 150, message = "Razao social com no maximo 150 caracteres") String razaoSocial,
        @Size(max = 150, message = "Nome fantasia com no maximo 150 caracteres") String nomeFantasia,
        @Size(max = 18, message = "Documento invalido") String documento,
        @Size(max = 30, message = "Segmento com no maximo 30 caracteres") String segmento) {
}
