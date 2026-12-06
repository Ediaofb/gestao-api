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

/** Entrada ou saida real de dinheiro em uma conta. */
@Entity
@Table(name = "movimento_financeiro")
@Getter
@Setter
@NoArgsConstructor
public class MovimentoFinanceiro {

    public static final String ENTRADA = "ENTRADA";
    public static final String SAIDA = "SAIDA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(name = "conta_id", nullable = false)
    private Long contaId;

    @Column(nullable = false, length = 7)
    private String tipo;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false)
    private LocalDate data;

    @Column(nullable = false, length = 150)
    private String descricao;

    @Column(length = 20)
    private String forma;

    @Column(name = "lancamento_id")
    private Long lancamentoId;

    @Column(name = "venda_id")
    private Long vendaId;

    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(nullable = false)
    private boolean estornado;

    /** UTC. */
    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;
}
