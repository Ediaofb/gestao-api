package br.com.lydero.gestao_api.plataforma.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Dados da empresa cliente e do primeiro administrador dela. */
public record NovaEmpresaRequest(
        @NotNull(message = "Informe os dados da empresa") @Valid EmpresaRequest empresa,
        @NotBlank(message = "Informe o nome do administrador") @Size(max = 120, message = "Nome com no maximo 120 caracteres") String adminNome,
        @NotBlank(message = "Informe o e-mail do administrador") @Email(message = "E-mail invalido") @Size(max = 150, message = "E-mail com no maximo 150 caracteres") String adminEmail,
        @NotBlank(message = "Informe a senha inicial") @Size(min = 8, max = 72, message = "A senha deve ter de 8 a 72 caracteres") String adminSenha) {
}
