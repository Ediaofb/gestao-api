package br.com.lydero.gestao_api.financeiro;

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

/** Onde o dinheiro fica: um caixa, uma conta de banco etc. */
@Entity
@Table(name = "conta_financeira")
@Getter
@Setter
@NoArgsConstructor
public class ContaFinanceira {

    public static final String CAIXA = "CAIXA";
    public static final String BANCO = "BANCO";
    public static final String OUTRA = "OUTRA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(nullable = false, length = 80)
    private String nome;

    @Column(nullable = false, length = 10)
    private String tipo = BANCO;

    @Column(name = "saldo_inicial", nullable = false, precision = 14, scale = 2)
    private BigDecimal saldoInicial = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean ativo = true;

    /** UTC. */
    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;
}
