package br.com.lydero.gestao_api.pdv;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** O que de fato saiu do estoque nesta venda (kits ja desmembrados nos seus produtos). */
@Entity
@Table(name = "venda_baixa_estoque")
@Getter
@Setter
@NoArgsConstructor
public class VendaBaixaEstoque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "venda_id", nullable = false)
    private Long vendaId;

    @Column(name = "produto_id", nullable = false)
    private Long produtoId;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal quantidade;
}
