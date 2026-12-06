package br.com.lydero.gestao_api.financeiro;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContaFinanceiraRepository extends JpaRepository<ContaFinanceira, Long> {

    List<ContaFinanceira> findByEmpresaIdOrderByNomeAsc(Long empresaId);

    List<ContaFinanceira> findByEmpresaIdAndAtivoTrueOrderByIdAsc(Long empresaId);

    Optional<ContaFinanceira> findByIdAndEmpresaId(Long id, Long empresaId);

    boolean existsByEmpresaIdAndNomeIgnoreCase(Long empresaId, String nome);

    boolean existsByEmpresaIdAndNomeIgnoreCaseAndIdNot(Long empresaId, String nome, Long id);
}
