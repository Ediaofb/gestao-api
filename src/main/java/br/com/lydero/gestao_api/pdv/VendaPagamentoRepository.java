package br.com.lydero.gestao_api.pdv;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VendaPagamentoRepository extends JpaRepository<VendaPagamento, Long> {

    List<VendaPagamento> findByVendaIdOrderByIdAsc(Long vendaId);

    List<VendaPagamento> findByVendaIdIn(Collection<Long> vendaIds);
}
