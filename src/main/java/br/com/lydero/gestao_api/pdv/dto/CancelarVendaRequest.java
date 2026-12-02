package br.com.lydero.gestao_api.pdv.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelarVendaRequest(
        @NotBlank(message = "Informe o motivo do cancelamento")
        @Size(min = 3, max = 255, message = "Motivo entre 3 e 255 caracteres")
        String motivo) {
}
