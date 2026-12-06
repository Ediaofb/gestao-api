package br.com.lydero.gestao_api.pdv.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record VendaRequest(
        Long clienteId,
        @NotEmpty(message = "Adicione pelo menos um item") List<@Valid ItemVendaRequest> itens,
        /** VALOR (R$) ou PERCENTUAL; vale para a venda inteira, depois dos descontos dos itens. */
        String descontoTipo,
        @DecimalMin(value = "0", message = "O desconto nao pode ser negativo") BigDecimal descontoValor,
        List<@Valid PagamentoRequest> pagamentos,
        /** Vencimento do fiado (opcional; padrao hoje + 30 dias). */
        LocalDate vencimentoFiado,
        @Size(max = 255, message = "Observacao com no maximo 255 caracteres") String observacao) {
}
