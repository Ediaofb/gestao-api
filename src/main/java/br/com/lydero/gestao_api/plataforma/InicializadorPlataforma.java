package br.com.lydero.gestao_api.plataforma;

import br.com.lydero.gestao_api.usuario.Usuario;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Se ainda nao existe nenhum super administrador, marca o primeiro usuario cadastrado (o administrador criado
 * na instalacao). Roda a cada subida e nao faz nada se ja houver algum.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class InicializadorPlataforma implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InicializadorPlataforma.class);

    private final PlataformaAdminRepository adminRepository;
    private final PlataformaUsuarioRepository usuarioRepository;

    public InicializadorPlataforma(PlataformaAdminRepository adminRepository,
                                   PlataformaUsuarioRepository usuarioRepository) {
        this.adminRepository = adminRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminRepository.count() > 0) {
            return;
        }
        usuarioRepository.findAll().stream().min((a, b) -> Long.compare(a.getId(), b.getId())).ifPresent(u -> {
            marcar(u);
            log.info("Super administrador da plataforma: {}", u.getEmail());
        });
    }

    private void marcar(Usuario u) {
        PlataformaAdmin p = new PlataformaAdmin();
        p.setUsuarioId(u.getId());
        p.setCriadoEm(LocalDateTime.now(ZoneOffset.UTC));
        adminRepository.save(p);
    }
}
