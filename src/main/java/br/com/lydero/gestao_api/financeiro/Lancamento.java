package br.com.lydero.gestao_api.financeiro;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Conta a receber ou a pagar. */
@Entity
@Table(name = "lancamento")
@Getter
@Setter
@NoArgsConstructor
public class Lancamento {

    public static final String RECEBER = "RECEBER";
    public static final String PAGAR = "PAGAR";
    public static final String ABERTO = "ABERTO";
    public static final String PAGO = "PAGO";
    public static final String CANCELADO = "CANCELADO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(nullable = false, length = 7)
    private String tipo;

    @Column(nullable = false, length = 150)
    private String descricao;

    @Column(length = 80)
    private String categoria;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal valor;

    @Column(name = "valor_pago", nullable = false, precision = 14, scale = 2)
    private BigDecimal valorPago = BigDecimal.ZERO;

    @Column(nullable = false)
    private LocalDate vencimento;

    @Column(nullable = false, length = 10)
    private String status = ABERTO;

    @Column(name = "quitado_em")
    private LocalDate quitadoEm;

    @Column(name = "cliente_id")
    private Long clienteId;

    @Column(length = 150)
    private String favorecido;

    @Column(name = "venda_id")
    private Long vendaId;

    @Column(name = "grupo_recorrencia", length = 36)
    private String grupoRecorrencia;

    private Integer parcela;

    @Column(name = "total_parcelas")
    private Integer totalParcelas;

    @Column(length = 500)
    private String observacao;

    /** UTC. */
    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "criado_por")
    private Long criadoPor;

    public BigDecimal getSaldo() {
        return valor.subtract(valorPago);
    }
}
