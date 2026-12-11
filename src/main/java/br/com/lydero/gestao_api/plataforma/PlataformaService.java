package br.com.lydero.gestao_api.plataforma;

import br.com.lydero.gestao_api.auditoria.AuditoriaService;
import br.com.lydero.gestao_api.common.UsuarioLogado;
import br.com.lydero.gestao_api.empresa.Empresa;
import br.com.lydero.gestao_api.plataforma.dto.EmpresaPlataformaDto;
import br.com.lydero.gestao_api.plataforma.dto.EmpresaRequest;
import br.com.lydero.gestao_api.plataforma.dto.NovaEmpresaRequest;
import br.com.lydero.gestao_api.plataforma.dto.UsuarioPlataformaDto;
import br.com.lydero.gestao_api.usuario.Usuario;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Administracao da plataforma: empresas clientes e seus administradores.
 * Cada empresa nova nasce com um administrador (que recebe todas as permissoes de todos os modulos).
 */
@Service
public class PlataformaService {

    private static final String MODULO_LOG = "PLATAFORMA";

    private final PlataformaEmpresaRepository empresaRepository;
    private final PlataformaUsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoria;

    public PlataformaService(PlataformaEmpresaRepository empresaRepository,
                             PlataformaUsuarioRepository usuarioRepository,
                             PasswordEncoder passwordEncoder,
                             AuditoriaService auditoria) {
        this.empresaRepository = empresaRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<EmpresaPlataformaDto> listar() {
        Map<Long, Long> quantidades = new HashMap<>();
        Map<Long, String> admins = new HashMap<>();
        for (Usuario u : usuarioRepository.findAll()) {
            quantidades.merge(u.getEmpresaId(), 1L, Long::sum);
            if (u.isAdmin()) {
                admins.merge(u.getEmpresaId(), u.getEmail(), (a, b) -> a.compareTo(b) <= 0 ? a : b);
            }
        }
        return empresaRepository.findAllByOrderByRazaoSocialAsc().stream()
                .map(e -> paraDto(e, quantidades.getOrDefault(e.getId(), 0L), admins.get(e.getId())))
                .toList();
    }

    @Transactional
    public EmpresaPlataformaDto criar(UsuarioLogado quem, NovaEmpresaRequest req) {
        EmpresaRequest dados = req.empresa();
        String documento = documento(dados.documento());
        if (documento != null && empresaRepository.existsByDocumento(documento)) {
            throw erro(HttpStatus.CONFLICT, "Ja existe uma empresa com este CNPJ/CPF");
        }
        String email = req.adminEmail().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw erro(HttpStatus.CONFLICT, "Este e-mail ja esta em uso por outro usuario");
        }

        Empresa e = new Empresa();
        aplicar(e, dados, documento);
        e = empresaRepository.save(e);

        Usuario admin = new Usuario();
        admin.setEmpresaId(e.getId());
        admin.setNome(req.adminNome().trim());
        admin.setEmail(email);
        admin.setSenhaHash(passwordEncoder.encode(req.adminSenha()));
        admin.setTipo(Usuario.TIPO_ADMIN);
        usuarioRepository.save(admin);

        auditoria.registrar(quem, "CRIAR", MODULO_LOG, "Empresa", e.getId(),
                "Empresa cliente criada: " + e.getRazaoSocial() + " (administrador " + email + ")");
        return paraDto(e, 1L, email);
    }

    @Transactional
    public EmpresaPlataformaDto atualizar(UsuarioLogado quem, Long id, EmpresaRequest dados) {
        Empresa e = empresa(id);
        String documento = documento(dados.documento());
        if (documento != null && empresaRepository.existsByDocumentoAndIdNot(documento, id)) {
            throw erro(HttpStatus.CONFLICT, "Ja existe uma empresa com este CNPJ/CPF");
        }
        aplicar(e, dados, documento);
        auditoria.registrar(quem, "EDITAR", MODULO_LOG, "Empresa", e.getId(), "Empresa editada: " + e.getRazaoSocial());
        return resumo(e);
    }

    @Transactional
    public EmpresaPlataformaDto situacao(UsuarioLogado quem, Long id, boolean ativar) {
        Empresa e = empresa(id);
        if (!ativar && e.getId().equals(quem.empresaId())) {
            throw erro(HttpStatus.CONFLICT, "Voce nao pode suspender a propria empresa");
        }
        e.setAtivo(ativar);
        auditoria.registrar(quem, ativar ? "REATIVAR" : "SUSPENDER", MODULO_LOG, "Empresa", e.getId(),
                (ativar ? "Empresa reativada: " : "Empresa suspensa: ") + e.getRazaoSocial());
        return resumo(e);
    }

    @Transactional(readOnly = true)
    public List<UsuarioPlataformaDto> usuarios(Long empresaId) {
        empresa(empresaId);
        return usuarioRepository.findByEmpresaIdOrderByNomeAsc(empresaId).stream()
                .map(u -> new UsuarioPlataformaDto(u.getId(), u.getNome(), u.getEmail(), u.getTipo(), u.isAtivo(),
                        u.getUltimoAcesso()))
                .toList();
    }

    @Transactional
    public void redefinirSenha(UsuarioLogado quem, Long empresaId, Long usuarioId, String novaSenha) {
        Usuario u = usuarioRepository.findByIdAndEmpresaId(usuarioId, empresaId)
                .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Usuario nao encontrado nesta empresa"));
        u.setSenhaHash(passwordEncoder.encode(novaSenha));
        auditoria.registrar(quem, "REDEFINIR_SENHA", MODULO_LOG, "Usuario", u.getId(),
                "Senha redefinida pela plataforma: " + u.getEmail());
    }

    // ---------------------------------------------------------------- apoio

    private Empresa empresa(Long id) {
        return empresaRepository.findById(id).orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Empresa nao encontrada"));
    }

    private EmpresaPlataformaDto resumo(Empresa e) {
        List<Usuario> usuarios = usuarioRepository.findByEmpresaIdOrderByNomeAsc(e.getId());
        String admin = usuarios.stream().filter(Usuario::isAdmin).map(Usuario::getEmail).sorted().findFirst().orElse(null);
        return paraDto(e, usuarios.size(), admin);
    }

    private static EmpresaPlataformaDto paraDto(Empresa e, long qtdUsuarios, String adminEmail) {
        return new EmpresaPlataformaDto(e.getId(), e.getRazaoSocial(), e.getNomeFantasia(), e.getDocumento(),
                e.getSegmento(), e.isAtivo(), e.getCriadoEm(), qtdUsuarios, adminEmail);
    }

    private static void aplicar(Empresa e, EmpresaRequest dados, String documento) {
        e.setRazaoSocial(dados.razaoSocial().trim());
        e.setNomeFantasia(texto(dados.nomeFantasia()));
        e.setDocumento(documento);
        String segmento = texto(dados.segmento());
        e.setSegmento(segmento == null ? "GERAL" : segmento);
    }

    /** So digitos; aceita CPF (11) ou CNPJ (14). Vazio vira null. */
    private static String documento(String valor) {
        if (valor == null) {
            return null;
        }
        String digitos = valor.replaceAll("\\D", "");
        if (digitos.isEmpty()) {
            return null;
        }
        if (digitos.length() != 11 && digitos.length() != 14) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Documento deve ter 11 (CPF) ou 14 (CNPJ) digitos");
        }
        return digitos;
    }

    private static String texto(String t) {
        if (t == null) {
            return null;
        }
        String s = t.trim();
        return s.isEmpty() ? null : s;
    }

    private static ResponseStatusException erro(HttpStatus status, String mensagem) {
        return new ResponseStatusException(status, mensagem);
    }
}
