package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.comum.*;
import br.vassouras.sustentavel.config.AppProperties;
import br.vassouras.sustentavel.dominio.Perfil;
import br.vassouras.sustentavel.dominio.TokenUsuario;
import br.vassouras.sustentavel.dominio.Usuario;
import br.vassouras.sustentavel.dto.AuthDtos.*;
import br.vassouras.sustentavel.repositorio.BairroRepository;
import br.vassouras.sustentavel.repositorio.PerfilRepository;
import br.vassouras.sustentavel.repositorio.TokenUsuarioRepository;
import br.vassouras.sustentavel.repositorio.UsuarioRepository;
import br.vassouras.sustentavel.seguranca.LimitadorTaxa;
import br.vassouras.sustentavel.seguranca.TokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

@Service
public class AuthService {
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.of("America/Sao_Paulo"));

    private final UsuarioRepository usuarios;
    private final PerfilRepository perfis;
    private final BairroRepository bairros;
    private final TokenUsuarioRepository tokens;
    private final PasswordEncoder encoder;
    private final CriptografiaService cripto;
    private final TokenService tokenService;
    private final EmailService email;
    private final LimitadorTaxa limitador;
    private final AppProperties props;

    public AuthService(UsuarioRepository usuarios, PerfilRepository perfis, BairroRepository bairros, TokenUsuarioRepository tokens,
                       PasswordEncoder encoder, CriptografiaService cripto, TokenService tokenService, EmailService email,
                       LimitadorTaxa limitador, AppProperties props) {
        this.usuarios = usuarios;
        this.perfis = perfis;
        this.bairros = bairros;
        this.tokens = tokens;
        this.encoder = encoder;
        this.cripto = cripto;
        this.tokenService = tokenService;
        this.email = email;
        this.limitador = limitador;
        this.props = props;
    }

    public static void validarForcaSenha(String senha) {
        if (senha == null || senha.length() < 8 || senha.length() > 72 || !senha.matches(".*[A-Za-z].*") || !senha.matches(".*\\d.*")) {
            throw new NegocioException("SENHA_FRACA", "A senha deve ter entre 8 e 72 caracteres, com letras e números.");
        }
    }

    private void limitar(String operacao, int max, Duration janela) {
        String chave = operacao + ":" + Requisicao.ip();
        if (!limitador.permitir(chave, max, janela)) {
            throw new LimiteExcedidoException("Muitas tentativas. Aguarde alguns minutos e tente novamente.");
        }
    }

    @Transactional
    public Usuario cadastrarCidadao(CadastroCidadaoRequest req) {
        limitar("cadastro", 10, Duration.ofHours(1));
        String cpf = Cpf.normalizar(req.cpf());
        if (!Cpf.valido(cpf)) throw new NegocioException("CPF_INVALIDO", "CPF inválido.");
        if (!Boolean.TRUE.equals(req.aceiteTermos())) throw new NegocioException("TERMOS", "É necessário aceitar a política de privacidade e os termos de uso.");
        validarForcaSenha(req.senha());
        String emailNorm = req.email().trim().toLowerCase(Locale.ROOT);
        if (usuarios.existsByEmailIgnoreCase(emailNorm)) throw new ConflitoException("Este e-mail já está cadastrado.");
        String cpfHash = cripto.hmac(cpf);
        if (usuarios.existsByCpfHash(cpfHash)) throw new ConflitoException("Este CPF já está cadastrado.");

        Usuario u = new Usuario();
        u.setTipo(Usuario.Tipo.CIDADAO);
        u.setNome(Textos.limpar(req.nome(), 150));
        u.setEmail(emailNorm);
        u.setSenhaHash(encoder.encode(req.senha()));
        u.setCpfHash(cpfHash);
        u.setCpfCifrado(cripto.cifrar(cpf));
        u.setCpfFinal(cpf.substring(9));
        u.setTelefone(req.telefone() == null ? null : req.telefone().replaceAll("[^\\d]", ""));
        if (req.bairroId() != null) u.setBairro(bairros.findById(req.bairroId()).orElseThrow(() -> new NegocioException("Bairro inválido.")));
        u.setEndereco(Textos.limpar(req.endereco(), 255));
        u.setConsentimentoEm(Instant.now());
        u.getPerfis().add(perfis.findByCodigo(Perfil.CIDADAO).orElseThrow());
        usuarios.save(u);
        enviarConfirmacao(u);
        return u;
    }

    private String novoToken(Usuario u, TokenUsuario.Tipo tipo, Duration validade) {
        String bruto = CriptografiaService.tokenAleatorio();
        TokenUsuario t = new TokenUsuario();
        t.setUsuario(u);
        t.setTipo(tipo);
        t.setTokenHash(CriptografiaService.sha256(bruto));
        t.setExpiraEm(Instant.now().plus(validade));
        tokens.save(t);
        return bruto;
    }

    private void enviarConfirmacao(Usuario u) {
        tokens.invalidarTodos(u.getId(), TokenUsuario.Tipo.CONFIRMACAO_EMAIL, Instant.now());
        String token = novoToken(u, TokenUsuario.Tipo.CONFIRMACAO_EMAIL, Duration.ofHours(24));
        email.enviar(u.getEmail(), "Confirme seu e-mail - Vassouras Sustentável",
                "Olá, " + u.getNome() + "!\n\nPara ativar sua conta na plataforma Vassouras Sustentável, acesse o link abaixo (válido por 24 horas):\n\n"
                        + props.getFrontendUrl() + "/confirmar-email?token=" + token
                        + "\n\nSe você não solicitou este cadastro, ignore esta mensagem.");
    }

    @Transactional(noRollbackFor = AutenticacaoException.class)
    public TokenResponse login(LoginRequest req) {
        limitar("login", 20, Duration.ofMinutes(5));
        Usuario u = usuarios.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new AutenticacaoException("CREDENCIAIS", "E-mail ou senha inválidos."));
        Instant agora = Instant.now();
        if (u.getBloqueadoAte() != null && u.getBloqueadoAte().isAfter(agora)) {
            throw new AutenticacaoException("CONTA_BLOQUEADA", "Conta temporariamente bloqueada por excesso de tentativas. Tente novamente após " + HORA.format(u.getBloqueadoAte()) + ".");
        }
        if (!encoder.matches(req.senha(), u.getSenhaHash())) {
            u.setTentativasLogin(u.getTentativasLogin() + 1);
            if (u.getTentativasLogin() >= props.getLogin().getMaxTentativas()) {
                u.setBloqueadoAte(agora.plus(props.getLogin().getMinutosBloqueio(), ChronoUnit.MINUTES));
                u.setTentativasLogin(0);
            }
            throw new AutenticacaoException("CREDENCIAIS", "E-mail ou senha inválidos.");
        }
        if (u.getStatus() != Usuario.Status.ATIVO) throw new AutenticacaoException("CONTA_INATIVA", "Conta inativa. Entre em contato com a Prefeitura.");
        if (u.getTipo() == Usuario.Tipo.CIDADAO && !u.isEmailConfirmado()) {
            throw new AutenticacaoException("EMAIL_NAO_CONFIRMADO", "Confirme seu e-mail antes de entrar. Verifique sua caixa de entrada.");
        }
        u.setTentativasLogin(0);
        u.setBloqueadoAte(null);
        u.setUltimoAcessoEm(agora);
        return emitir(u);
    }

    private TokenResponse emitir(Usuario u) {
        String refresh = novoToken(u, TokenUsuario.Tipo.REFRESH, Duration.ofDays(props.getJwt().getRefreshDias()));
        return new TokenResponse(tokenService.gerarAcesso(u), refresh, tokenService.segundosExpiracao(), UsuarioResumo.de(u));
    }

    @Transactional(noRollbackFor = AutenticacaoException.class)
    public TokenResponse renovar(String refreshToken) {
        TokenUsuario t = tokens.findByTokenHash(CriptografiaService.sha256(refreshToken))
                .filter(x -> x.getTipo() == TokenUsuario.Tipo.REFRESH)
                .orElseThrow(() -> new AutenticacaoException("SESSAO_EXPIRADA", "Sessão expirada. Entre novamente."));
        if (t.getUsadoEm() != null) {
            // Reutilização de refresh token: possível roubo. Revoga todas as sessões do usuário.
            tokens.invalidarTodos(t.getUsuario().getId(), TokenUsuario.Tipo.REFRESH, Instant.now());
            throw new AutenticacaoException("SESSAO_EXPIRADA", "Sessão expirada. Entre novamente.");
        }
        if (!t.valido()) throw new AutenticacaoException("SESSAO_EXPIRADA", "Sessão expirada. Entre novamente.");
        t.setUsadoEm(Instant.now());
        Usuario u = t.getUsuario();
        if (u.getStatus() != Usuario.Status.ATIVO) throw new AutenticacaoException("CONTA_INATIVA", "Conta inativa.");
        return emitir(u);
    }

    @Transactional
    public void sair(String refreshToken) {
        if (refreshToken == null) return;
        tokens.findByTokenHash(CriptografiaService.sha256(refreshToken)).ifPresent(t -> {
            if (t.getUsadoEm() == null) t.setUsadoEm(Instant.now());
        });
    }

    @Transactional
    public void confirmarEmail(String token) {
        TokenUsuario t = tokens.findByTokenHash(CriptografiaService.sha256(token))
                .filter(x -> x.getTipo() == TokenUsuario.Tipo.CONFIRMACAO_EMAIL && x.valido())
                .orElseThrow(() -> new NegocioException("TOKEN_INVALIDO", "Link de confirmação inválido ou expirado."));
        t.setUsadoEm(Instant.now());
        t.getUsuario().setEmailConfirmado(true);
    }

    @Transactional
    public void reenviarConfirmacao(String emailInformado) {
        limitar("reenvio", 5, Duration.ofHours(1));
        usuarios.findByEmailIgnoreCase(emailInformado.trim())
                .filter(u -> !u.isEmailConfirmado() && u.getStatus() == Usuario.Status.ATIVO)
                .ifPresent(this::enviarConfirmacao);
    }

    @Transactional
    public void solicitarRecuperacao(String emailInformado) {
        limitar("recuperacao", 5, Duration.ofHours(1));
        usuarios.findByEmailIgnoreCase(emailInformado.trim()).filter(u -> u.getStatus() == Usuario.Status.ATIVO).ifPresent(u -> {
            tokens.invalidarTodos(u.getId(), TokenUsuario.Tipo.RECUPERACAO_SENHA, Instant.now());
            String token = novoToken(u, TokenUsuario.Tipo.RECUPERACAO_SENHA, Duration.ofHours(1));
            email.enviar(u.getEmail(), "Recuperação de senha - Vassouras Sustentável",
                    "Olá, " + u.getNome() + ".\n\nRecebemos um pedido para redefinir sua senha. Acesse o link abaixo (válido por 1 hora):\n\n"
                            + props.getFrontendUrl() + "/redefinir-senha?token=" + token
                            + "\n\nSe você não fez este pedido, ignore esta mensagem; sua senha continua a mesma.");
        });
    }

    @Transactional
    public void redefinirSenha(String token, String novaSenha) {
        validarForcaSenha(novaSenha);
        TokenUsuario t = tokens.findByTokenHash(CriptografiaService.sha256(token))
                .filter(x -> x.getTipo() == TokenUsuario.Tipo.RECUPERACAO_SENHA && x.valido())
                .orElseThrow(() -> new NegocioException("TOKEN_INVALIDO", "Link de recuperação inválido ou expirado."));
        t.setUsadoEm(Instant.now());
        Usuario u = t.getUsuario();
        u.setSenhaHash(encoder.encode(novaSenha));
        u.setTentativasLogin(0);
        u.setBloqueadoAte(null);
        // Quem recupera a senha pelo e-mail comprova a posse do endereço
        u.setEmailConfirmado(true);
        tokens.invalidarTodos(u.getId(), TokenUsuario.Tipo.REFRESH, Instant.now());
    }

    @Transactional
    public void alterarSenha(Long usuarioId, String senhaAtual, String novaSenha) {
        Usuario u = usuarios.findById(usuarioId).orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
        if (!encoder.matches(senhaAtual, u.getSenhaHash())) throw new NegocioException("SENHA_ATUAL", "Senha atual incorreta.");
        validarForcaSenha(novaSenha);
        u.setSenhaHash(encoder.encode(novaSenha));
        tokens.invalidarTodos(u.getId(), TokenUsuario.Tipo.REFRESH, Instant.now());
    }
}
