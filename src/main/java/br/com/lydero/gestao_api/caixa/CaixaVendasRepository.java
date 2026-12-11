package br.com.lydero.gestao_api.caixa;

import br.com.lydero.gestao_api.pdv.VendaPagamento;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Totais das vendas concluidas de um turno. */
public interface CaixaVendasRepository extends JpaRepository<VendaPagamento, Long> {

    /** {forma, soma} por forma de pagamento (valores ja sem o troco). */
    @Query("select p.forma, sum(p.valor) from VendaPagamento p, Venda v "
            + "where p.vendaId = v.id and v.turnoId = :turnoId and v.status = 'CONCLUIDA' group by p.forma")
    List<Object[]> totaisPorForma(@Param("turnoId") Long turnoId);

    /** Uma linha: {quantidade, soma dos totais}. */
    @Query("select count(v), coalesce(sum(v.total), 0) from Venda v where v.turnoId = :turnoId and v.status = 'CONCLUIDA'")
    List<Object[]> totalDeVendas(@Param("turnoId") Long turnoId);
}
