package br.com.lydero.gestao_api.pdv;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Cabecalho de uma venda do PDV. */
@Entity
@Table(name = "venda")
@Getter
@Setter
@NoArgsConstructor
public class Venda {

    public static final String CONCLUIDA = "CONCLUIDA";
    public static final String CANCELADA = "CANCELADA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(nullable = false)
    private Long numero;

    @Column(name = "cliente_id")
    private Long clienteId;

    @Column(name = "usuario_id")
    private Long usuarioId;

    /** Turno de caixa em que a venda foi feita (null nas vendas anteriores ao controle de caixa). */
    @Column(name = "turno_id")
    private Long turnoId;

    @Column(nullable = false, length = 12)
    private String status = CONCLUIDA;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal desconto = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal troco = BigDecimal.ZERO;

    @Column(length = 255)
    private String observacao;

    /** UTC. */
    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "cancelada_em")
    private LocalDateTime canceladaEm;

    @Column(name = "cancelada_por")
    private Long canceladaPor;

    @Column(name = "motivo_cancelamento", length = 255)
    private String motivoCancelamento;
}
