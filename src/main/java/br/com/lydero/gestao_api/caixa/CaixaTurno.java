package br.com.lydero.gestao_api.caixa;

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

@Entity
@Table(name = "caixa_turno")
@Getter
@Setter
@NoArgsConstructor
public class CaixaTurno {

    public static final String ABERTO = "ABERTO";
    public static final String FECHADO = "FECHADO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(nullable = false, length = 10)
    private String status = ABERTO;

    @Column(name = "aberto_em", nullable = false)
    private LocalDateTime abertoEm;

    @Column(name = "valor_abertura", nullable = false, precision = 14, scale = 2)
    private BigDecimal valorAbertura = BigDecimal.ZERO;

    @Column(name = "fechado_em")
    private LocalDateTime fechadoEm;

    @Column(name = "fechado_por")
    private Long fechadoPor;

    @Column(name = "valor_esperado", precision = 14, scale = 2)
    private BigDecimal valorEsperado;

    @Column(name = "valor_contado", precision = 14, scale = 2)
    private BigDecimal valorContado;

    @Column(precision = 14, scale = 2)
    private BigDecimal diferenca;

    @Column(length = 255)
    private String observacao;

    public boolean isAberto() {
        return ABERTO.equals(status);
    }
}
