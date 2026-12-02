package br.com.lydero.gestao_api.pdv;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VendaItemRepository extends JpaRepository<VendaItem, Long> {

    List<VendaItem> findByVendaIdOrderByIdAsc(Long vendaId);
}
