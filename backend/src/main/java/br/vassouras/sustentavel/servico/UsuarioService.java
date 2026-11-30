package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.comum.*;
import br.vassouras.sustentavel.dominio.*;
import br.vassouras.sustentavel.dto.AdminDtos.*;
import br.vassouras.sustentavel.dto.CidadaoDtos.*;
import br.vassouras.sustentavel.repositorio.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class UsuarioService {
    private final UsuarioRepository usuarios;
    private final FuncionarioRepository funcionarios;
    private final PerfilRepository perfis;
    private final BairroRepository bairros;
    private final EntregaRepository entregas;
    private final MovimentacaoPontosRepository movimentacoes;
    private final NotificacaoRepository notificacoes;
    private final TokenUsuarioRepository tokens;
    private final PasswordEncoder encoder;
    private final AuditoriaService auditoria;
    private final EmailService email;
    private final br.vassouras.sustentavel.config.AppProperties props;

    public UsuarioService(UsuarioRepository usuarios, FuncionarioRepository funcionarios, PerfilRepository perfis, BairroRepository bairros,
                          EntregaRepository entregas, MovimentacaoPontosRepository movimentacoes, NotificacaoRepository notificacoes,
                          TokenUsuarioRepository tokens, PasswordEncoder encoder, AuditoriaService auditoria, EmailService email,
                          br.vassouras.sustentavel.config.AppProperties props) {
        this.usuarios = usuarios;
        this.funcionarios = funcionarios;
        this.perfis = perfis;
        this.bairros = bairros;
        this.entregas = entregas;
        this.movimentacoes = movimentacoes;
        this.notificacoes = notificacoes;
        this.tokens = tokens;
        this.encoder = encoder;
        this.auditoria = auditoria;
        this.email = email;
        this.props = props;
    }

    // ---------------- Cidadão: meus dados ----------------
    @Transactional(readOnly = true)
    public MeusDadosDto meusDados(Long id) {
        return MeusDadosDto.de(usuarios.findById(id).orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado")));
    }

    @Transactional
    public MeusDadosDto atualizarDados(Long id, AtualizarDadosRequest r) {
        Usuario u = usuarios.findById(id).orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
        u.setNome(Textos.limpar(r.nome(), 150));
        u.setTelefone(Textos.vazio(r.telefone()) ? null : r.telefone().replaceAll("\\D", ""));
        u.setBairro(r.bairroId() == null ? null : bairros.findById(r.bairroId()).orElseThrow(() -> new NegocioException("Bairro inválido")));
        u.setEndereco(Textos.limpar(r.endereco(), 255));
        return MeusDadosDto.de(u);
    }

    @Transactional(readOnly = true)
    public ResumoCidadao resumo(Long id) {
        long pend = entregas.count(Especificacoes.<Entrega>igual("usuario.id", id).and((r, q, cb) -> r.get("status").in(Entrega.Status.PENDENTE, Entrega.Status.EM_REVISAO)));
        long apr = entregas.count(Especificacoes.<Entrega>igual("usuario.id", id).and(Especificacoes.igual("status", Entrega.Status.APROVADA)));
        long rec = entregas.count(Especificacoes.<Entrega>igual("usuario.id", id).and(Especificacoes.igual("status", Entrega.Status.RECUSADA)));
        return new ResumoCidadao(movimentacoes.saldo(id), pend, apr, rec, notificacoes.countByUsuarioIdAndLidaFalse(id));
    }

    // ---------------- Admin: cidadãos ----------------
    @Transactional(readOnly = true)
    public Pagina<CidadaoAdminDto> listarCidadaos(String texto, Long bairroId, Usuario.Status status, int pagina, int tamanho) {
        Specification<Usuario> spec = Especificacoes.<Usuario>igual("tipo", Usuario.Tipo.CIDADAO)
                .and(Especificacoes.contem(texto, "nome", "email")).and(Especificacoes.igual("bairro.id", bairroId)).and(Especificacoes.igual("status", status));
        return Pagina.de(usuarios.findAll(spec, PageRequest.of(pagina, Math.min(tamanho, 100), Sort.by("nome"))), this::cidadaoDto);
    }

    private CidadaoAdminDto cidadaoDto(Usuario u) {
        // E-mail e telefone completos apenas para o administrador geral (minimização de dados - LGPD).
        boolean admin = br.vassouras.sustentavel.seguranca.UsuarioAutenticado.possui(Perfil.ADMIN);
        String emailExibido = admin ? u.getEmail() : EmailService.mascarar(u.getEmail());
        String tel = u.getTelefone() == null ? null : (admin ? u.getTelefone() : "*****" + u.getTelefone().substring(Math.max(0, u.getTelefone().length() - 4)));
        return new CidadaoAdminDto(u.getId(), u.getNome(), emailExibido, u.getCpfMascarado(), tel, u.getBairro() == null ? null : u.getBairro().getNome(),
                u.getStatus().name(), u.isEmailConfirmado(), movimentacoes.saldo(u.getId()), u.getEntregasBloqueadasAte(), u.getUltimoAcessoEm(), u.getCriadoEm());
    }

    @Transactional(readOnly = true)
    public CidadaoAdminDto cidadao(Long id) {
        return usuarios.findById(id).filter(u -> u.getTipo() == Usuario.Tipo.CIDADAO).map(this::cidadaoDto).orElseThrow(() -> new NaoEncontradoException("Cidadão não encontrado"));
    }

    @Transactional
    public void alterarStatus(Long id, Usuario.Status status, String motivo) {
        Usuario u = usuarios.findById(id).orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
        if (u.getId().equals(br.vassouras.sustentavel.seguranca.UsuarioAutenticado.id())) throw new NegocioException("Você não pode alterar a situação da própria conta.");
        if (u.getTipo() == Usuario.Tipo.FUNCIONARIO && !br.vassouras.sustentavel.seguranca.UsuarioAutenticado.possui(Perfil.ADMIN)) {
            throw new AcessoNegadoException("Somente administradores alteram contas de funcionários.");
        }
        u.setStatus(status);
        if (status != Usuario.Status.ATIVO) tokens.invalidarTodos(u.getId(), TokenUsuario.Tipo.REFRESH, Instant.now());
        auditoria.registrar("ALTERAR_STATUS", "usuarios", id, status + (motivo == null ? "" : " - " + motivo));
    }

    @Transactional
    public void desbloquearEntregas(Long id) {
        Usuario u = usuarios.findById(id).orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
        u.setEntregasBloqueadasAte(null);
        auditoria.registrar("DESBLOQUEAR_ENTREGAS", "usuarios", id, null);
    }

    // ---------------- Admin: funcionários ----------------
    @Transactional(readOnly = true)
    public Pagina<FuncionarioDto> listarFuncionarios(String texto, int pagina, int tamanho) {
        Specification<Funcionario> spec = Especificacoes.contem(texto, "usuario.nome", "usuario.email", "setor", "cargo");
        return Pagina.de(funcionarios.findAll(spec, PageRequest.of(pagina, Math.min(tamanho, 100), Sort.by("usuario.nome"))), FuncionarioDto::de);
    }

    @Transactional(readOnly = true)
    public List<FuncionarioDto> todosFuncionariosAtivos() {
        return funcionarios.findAll(Sort.by("usuario.nome")).stream().filter(f -> f.getUsuario().getStatus() == Usuario.Status.ATIVO).map(FuncionarioDto::de).toList();
    }

    @Transactional
    public FuncionarioDto salvarFuncionario(Long id, FuncionarioRequest r, Long adminId) {
        String emailNorm = r.email().trim().toLowerCase(Locale.ROOT);
        Funcionario f;
        Usuario u;
        boolean novo = id == null;
        if (novo) {
            if (usuarios.existsByEmailIgnoreCase(emailNorm)) throw new ConflitoException("E-mail já cadastrado.");
            if (Textos.vazio(r.senha())) throw new NegocioException("Informe uma senha inicial para o funcionário.");
            u = new Usuario();
            u.setTipo(Usuario.Tipo.FUNCIONARIO);
            u.setEmailConfirmado(true);
            f = new Funcionario();
            f.setUsuario(u);
            f.setCriadoPor(usuarios.getReferenceById(adminId));
        } else {
            f = funcionarios.findById(id).orElseThrow(() -> new NaoEncontradoException("Funcionário não encontrado"));
            u = f.getUsuario();
            usuarios.findByEmailIgnoreCase(emailNorm).filter(x -> !x.getId().equals(u.getId())).ifPresent(x -> { throw new ConflitoException("E-mail já cadastrado."); });
            if (u.getId().equals(adminId) && !r.perfis().contains(Perfil.ADMIN)) throw new NegocioException("Você não pode remover o próprio perfil de administrador.");
        }
        if (!Textos.vazio(r.matricula()) && funcionarios.existsByMatricula(r.matricula()) && (novo || !r.matricula().equals(f.getMatricula()))) {
            throw new ConflitoException("Matrícula já cadastrada.");
        }
        if (!Textos.vazio(r.senha())) {
            AuthService.validarForcaSenha(r.senha());
            u.setSenhaHash(encoder.encode(r.senha()));
        }
        u.setNome(Textos.limpar(r.nome(), 150));
        u.setEmail(emailNorm);
        if (r.status() != null) u.setStatus(r.status());
        Set<Perfil> ps = new HashSet<>();
        for (String codigo : r.perfis()) ps.add(perfis.findByCodigo(codigo).orElseThrow(() -> new NegocioException("Perfil inválido: " + codigo)));
        String perfisAntes = u.getPerfis().stream().map(Perfil::getCodigo).sorted().toList().toString();
        u.getPerfis().clear();
        u.getPerfis().addAll(ps);
        usuarios.save(u);
        f.setMatricula(Textos.vazio(r.matricula()) ? null : r.matricula().trim());
        f.setSetor(r.setor().trim());
        f.setCargo(r.cargo().trim());
        funcionarios.save(f);
        auditoria.registrar(novo ? "CRIAR" : "EDITAR", "funcionarios", f.getId(), "email=" + emailNorm + " perfis: " + (novo ? "" : perfisAntes + " -> ") + r.perfis());
        if (novo) email.enviar(emailNorm, "Acesso ao painel - Vassouras Sustentável",
                "Olá, " + u.getNome() + ".\n\nSeu acesso ao painel administrativo foi criado. Entre em " + props.getFrontendUrl()
                        + "/entrar com este e-mail e a senha inicial informada pelo administrador. Recomendamos alterá-la no primeiro acesso.");
        return FuncionarioDto.de(f);
    }
}
