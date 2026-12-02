package br.com.lydero.gestao_api.pdv;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VendaBaixaEstoqueRepository extends JpaRepository<VendaBaixaEstoque, Long> {

    List<VendaBaixaEstoque> findByVendaId(Long vendaId);
}
