package br.vassouras.sustentavel.integracao;

import br.vassouras.sustentavel.comum.CriptografiaService;
import br.vassouras.sustentavel.dominio.*;
import br.vassouras.sustentavel.repositorio.*;
import br.vassouras.sustentavel.seguranca.LimitadorTaxa;
import br.vassouras.sustentavel.servico.EmailService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base dos testes de integração: sobe um PostgreSQL real via Testcontainers, aplica as migrations do Flyway
 * e exercita a API completa com MockMvc (segurança, validação, transações e restrições do banco).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegracaoBase {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected UsuarioRepository usuarios;
    @Autowired protected PerfilRepository perfis;
    @Autowired protected FuncionarioRepository funcionarios;
    @Autowired protected BairroRepository bairros;
    @Autowired protected MaterialRepository materiais;
    @Autowired protected PontoEntregaRepository pontos;
    @Autowired protected RegraPontuacaoRepository regras;
    @Autowired protected PasswordEncoder encoder;
    @Autowired protected CriptografiaService cripto;
    @Autowired protected LimitadorTaxa limitador;
    @MockitoBean protected EmailService email;

    protected static final String SENHA = "Senha12345";

    @BeforeEach
    void limparLimitador() {
        limitador.limpar();
    }

    protected String unico() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    protected Usuario criarCidadao() {
        Usuario u = new Usuario();
        u.setTipo(Usuario.Tipo.CIDADAO);
        u.setNome("Cidadão Teste");
        u.setEmail("c" + unico() + "@teste.local");
        u.setSenhaHash(encoder.encode(SENHA));
        String cpf = UUID.randomUUID().toString();
        u.setCpfHash(cripto.hmac(cpf));
        u.setCpfCifrado(cripto.cifrar(cpf));
        u.setCpfFinal("00");
        u.setEmailConfirmado(true);
        u.getPerfis().add(perfis.findByCodigo(Perfil.CIDADAO).orElseThrow());
        return usuarios.save(u);
    }

    protected Usuario criarFuncionario(String... codigos) {
        Usuario u = new Usuario();
        u.setTipo(Usuario.Tipo.FUNCIONARIO);
        u.setNome("Funcionário Teste");
        u.setEmail("f" + unico() + "@prefeitura.local");
        u.setSenhaHash(encoder.encode(SENHA));
        u.setEmailConfirmado(true);
        for (String c : codigos) u.getPerfis().add(perfis.findByCodigo(c).orElseThrow());
        usuarios.save(u);
        Funcionario f = new Funcionario();
        f.setUsuario(u);
        f.setSetor("Meio Ambiente");
        f.setCargo("Teste");
        funcionarios.save(f);
        return u;
    }

    protected String token(Usuario u) throws Exception {
        String r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + u.getEmail() + "\",\"senha\":\"" + SENHA + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(r).get("tokenAcesso").asText();
    }

    protected PontoEntrega criarPonto(double lat, double lon, int raio, PontoEntrega.ModoValidacao modo, String... codigosMateriais) {
        Bairro b = new Bairro();
        b.setCodigo("B-" + unico());
        b.setNome("Bairro Teste");
        bairros.save(b);
        PontoEntrega p = new PontoEntrega();
        p.setCodigo("PEV-" + unico());
        p.setNome("Ponto Teste");
        p.setEndereco("Rua Teste");
        p.setBairro(b);
        p.setLatitude(BigDecimal.valueOf(lat));
        p.setLongitude(BigDecimal.valueOf(lon));
        p.setRaioMetros(raio);
        p.setModoValidacao(modo);
        p.setQrToken(CriptografiaService.tokenAleatorio());
        for (String c : codigosMateriais) p.getMateriais().add(materiais.findByCodigo(c).orElseThrow());
        return pontos.save(p);
    }

    protected void criarRegra(String codigoMaterial, String pontosPorUnidade, Integer limite) {
        Material m = materiais.findByCodigo(codigoMaterial).orElseThrow();
        regras.findByTipoAtividadeAndMaterialIdAndAtivaTrue(RegraPontuacao.TipoAtividade.ENTREGA_MATERIAL, m.getId()).forEach(r -> { r.setAtiva(false); regras.save(r); });
        RegraPontuacao r = new RegraPontuacao();
        r.setCodigo("R-" + unico());
        r.setNome("Regra teste");
        r.setTipoAtividade(RegraPontuacao.TipoAtividade.ENTREGA_MATERIAL);
        r.setMaterial(m);
        r.setPontosPorUnidade(new BigDecimal(pontosPorUnidade));
        r.setLimitePontosPeriodo(limite);
        r.setPeriodoLimiteDias(limite == null ? null : 30);
        regras.save(r);
    }

    protected ResultActions postJson(String url, String token, Object corpo) throws Exception {
        var req = post(url).contentType(MediaType.APPLICATION_JSON).content(corpo instanceof String s ? s : json.writeValueAsString(corpo));
        if (token != null) req.header("Authorization", token);
        return mvc.perform(req);
    }

    protected ResultActions get(String url, String token) throws Exception {
        var req = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(url);
        if (token != null) req.header("Authorization", token);
        return mvc.perform(req);
    }

    protected JsonNode corpo(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    protected long saldo(Usuario u) {
        Long s = jdbc.queryForObject("select coalesce(sum(pontos),0) from movimentacoes_pontos where usuario_id = ?", Long.class, u.getId());
        return s == null ? 0 : s;
    }

    protected static Set<String> perfisTodos() {
        return Set.of(Perfil.ADMIN, Perfil.GESTOR_AMBIENTAL, Perfil.OPERADOR_COLETA, Perfil.FISCAL, Perfil.GESTOR_CAMPANHAS);
    }
}
