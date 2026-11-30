package br.vassouras.sustentavel.unidade;

import br.vassouras.sustentavel.comum.*;
import br.vassouras.sustentavel.config.AppProperties;
import br.vassouras.sustentavel.dominio.Perfil;
import br.vassouras.sustentavel.dominio.Usuario;
import br.vassouras.sustentavel.dto.AuthDtos.CadastroCidadaoRequest;
import br.vassouras.sustentavel.dto.AuthDtos.LoginRequest;
import br.vassouras.sustentavel.repositorio.*;
import br.vassouras.sustentavel.seguranca.LimitadorTaxa;
import br.vassouras.sustentavel.seguranca.TokenService;
import br.vassouras.sustentavel.servico.AuthService;
import br.vassouras.sustentavel.servico.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {
    @Mock UsuarioRepository usuarios;
    @Mock PerfilRepository perfis;
    @Mock BairroRepository bairros;
    @Mock TokenUsuarioRepository tokens;
    @Mock TokenService tokenService;
    @Mock EmailService email;
    BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    AppProperties props = Fixtures.props();
    AuthService auth;

    @BeforeEach
    void setUp() {
        auth = new AuthService(usuarios, perfis, bairros, tokens, encoder, new CriptografiaService(props), tokenService, email, new LimitadorTaxa(), props);
        Perfil p = new Perfil();
        p.setCodigo(Perfil.CIDADAO);
        when(perfis.findByCodigo(Perfil.CIDADAO)).thenReturn(Optional.of(p));
        when(usuarios.save(any())).thenAnswer(i -> { Usuario u = i.getArgument(0); u.setId(1L); return u; });
    }

    private CadastroCidadaoRequest req(String cpf, String email, String senha) {
        return new CadastroCidadaoRequest("Maria da Silva", cpf, email, "24999990000", senha, null, null, true);
    }

    @Test
    void cadastroValidoArmazenaCpfProtegidoEEnviaConfirmacao() {
        Usuario u = auth.cadastrarCidadao(req("529.982.247-25", "Maria@Teste.local", "Senha1234"));
        assertThat(u.getEmail()).isEqualTo("maria@teste.local");
        assertThat(u.getCpfCifrado()).doesNotContain("52998224725");
        assertThat(u.getCpfHash()).hasSize(64);
        assertThat(u.getCpfFinal()).isEqualTo("25");
        assertThat(u.getSenhaHash()).startsWith("$2");
        assertThat(u.isEmailConfirmado()).isFalse();
        verify(email).enviar(eq("maria@teste.local"), contains("Confirme"), contains("/confirmar-email?token="));
    }

    @Test
    void cadastroRejeitaEmailDuplicado() {
        when(usuarios.existsByEmailIgnoreCase("maria@teste.local")).thenReturn(true);
        assertThatThrownBy(() -> auth.cadastrarCidadao(req("52998224725", "maria@teste.local", "Senha1234")))
                .isInstanceOf(ConflitoException.class).hasMessageContaining("e-mail");
    }

    @Test
    void cadastroRejeitaCpfDuplicado() {
        when(usuarios.existsByCpfHash(anyString())).thenReturn(true);
        assertThatThrownBy(() -> auth.cadastrarCidadao(req("52998224725", "outra@teste.local", "Senha1234")))
                .isInstanceOf(ConflitoException.class).hasMessageContaining("CPF");
    }

    @Test
    void cadastroRejeitaCpfInvalidoESenhaFraca() {
        assertThatThrownBy(() -> auth.cadastrarCidadao(req("111.111.111-11", "a@teste.local", "Senha1234"))).isInstanceOf(NegocioException.class).hasMessageContaining("CPF");
        assertThatThrownBy(() -> auth.cadastrarCidadao(req("52998224725", "a@teste.local", "somenteletras"))).isInstanceOf(NegocioException.class).hasMessageContaining("senha");
    }

    @Test
    void loginBloqueiaAposTentativasInvalidas() {
        Usuario u = Fixtures.cidadao(5);
        u.setSenhaHash(encoder.encode("Correta123"));
        when(usuarios.findByEmailIgnoreCase(anyString())).thenReturn(Optional.of(u));
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> auth.login(new LoginRequest(u.getEmail(), "errada"))).isInstanceOf(AutenticacaoException.class);
        }
        assertThat(u.getBloqueadoAte()).isAfter(Instant.now());
        assertThatThrownBy(() -> auth.login(new LoginRequest(u.getEmail(), "Correta123")))
                .isInstanceOf(AutenticacaoException.class).hasMessageContaining("bloqueada");
    }

    @Test
    void loginExigeEmailConfirmadoParaCidadao() {
        Usuario u = Fixtures.cidadao(6);
        u.setEmailConfirmado(false);
        u.setSenhaHash(encoder.encode("Correta123"));
        when(usuarios.findByEmailIgnoreCase(anyString())).thenReturn(Optional.of(u));
        assertThatThrownBy(() -> auth.login(new LoginRequest(u.getEmail(), "Correta123")))
                .isInstanceOfSatisfying(AutenticacaoException.class, e -> assertThat(e.getCodigo()).isEqualTo("EMAIL_NAO_CONFIRMADO"));
    }

    @Test
    void loginValidoEmiteTokensEZeraTentativas() {
        Usuario u = Fixtures.cidadao(7);
        u.setTentativasLogin(3);
        u.setSenhaHash(encoder.encode("Correta123"));
        when(usuarios.findByEmailIgnoreCase(anyString())).thenReturn(Optional.of(u));
        when(tokenService.gerarAcesso(u)).thenReturn("jwt");
        var r = auth.login(new LoginRequest(u.getEmail(), "Correta123"));
        assertThat(r.tokenAcesso()).isEqualTo("jwt");
        assertThat(r.refreshToken()).isNotBlank();
        assertThat(u.getTentativasLogin()).isZero();
        assertThat(u.getUltimoAcessoEm()).isCloseTo(Instant.now(), within(5, ChronoUnit.SECONDS));
    }

    @Test
    void loginContaInativa() {
        Usuario u = Fixtures.cidadao(8);
        u.setStatus(Usuario.Status.INATIVO);
        u.setSenhaHash(encoder.encode("Correta123"));
        when(usuarios.findByEmailIgnoreCase(anyString())).thenReturn(Optional.of(u));
        assertThatThrownBy(() -> auth.login(new LoginRequest(u.getEmail(), "Correta123"))).isInstanceOf(AutenticacaoException.class).hasMessageContaining("inativa");
    }
}
