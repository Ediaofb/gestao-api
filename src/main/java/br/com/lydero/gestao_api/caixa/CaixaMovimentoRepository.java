package br.com.lydero.gestao_api.caixa;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CaixaMovimentoRepository extends JpaRepository<CaixaMovimento, Long> {

    List<CaixaMovimento> findByTurnoIdOrderByIdAsc(Long turnoId);
}
