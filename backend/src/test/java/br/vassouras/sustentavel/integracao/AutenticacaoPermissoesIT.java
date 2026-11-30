package br.vassouras.sustentavel.integracao;

import br.vassouras.sustentavel.dominio.Perfil;
import br.vassouras.sustentavel.dominio.Usuario;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AutenticacaoPermissoesIT extends IntegracaoBase {

    @Test
    void fluxoCompletoCadastroConfirmacaoLogin() throws Exception {
        String emailNovo = "novo" + unico() + "@teste.local";
        Map<String, Object> cad = Map.of("nome", "Ana Teste", "cpf", "111.444.777-35", "email", emailNovo, "telefone", "24999990000",
                "senha", "Senha12345", "aceiteTermos", true);
        jdbc.update("delete from usuario_perfis where usuario_id in (select id from usuarios where cpf_hash = ?)", cripto.hmac("11144477735"));
        jdbc.update("delete from usuarios where cpf_hash = ?", cripto.hmac("11144477735"));
        postJson("/api/auth/cadastro", null, cad).andExpect(status().isCreated());
        // CPF e e-mail não podem ser reutilizados
        postJson("/api/auth/cadastro", null, Map.of("nome", "Outra", "cpf", "11144477735", "email", "outro" + unico() + "@teste.local", "senha", "Senha12345", "aceiteTermos", true))
                .andExpect(status().isConflict());
        postJson("/api/auth/cadastro", null, Map.of("nome", "Outra", "cpf", "52998224725", "email", emailNovo.toUpperCase(), "senha", "Senha12345", "aceiteTermos", true))
                .andExpect(status().isConflict());
        // Login bloqueado até confirmar o e-mail
        postJson("/api/auth/login", null, Map.of("email", emailNovo, "senha", "Senha12345")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.codigo").value("EMAIL_NAO_CONFIRMADO"));

        ArgumentCaptor<String> corpo = ArgumentCaptor.forClass(String.class);
        verify(email).enviar(eq(emailNovo), anyString(), corpo.capture());
        Matcher m = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(corpo.getValue());
        assertThat(m.find()).isTrue();
        postJson("/api/auth/confirmar-email", null, Map.of("token", m.group(1))).andExpect(status().isOk());
        postJson("/api/auth/confirmar-email", null, Map.of("token", m.group(1))).andExpect(status().isUnprocessableEntity());

        var login = corpo(postJson("/api/auth/login", null, Map.of("email", emailNovo, "senha", "Senha12345")).andExpect(status().isOk()));
        String access = "Bearer " + login.get("tokenAcesso").asText();
        get("/api/me", access).andExpect(status().isOk()).andExpect(jsonPath("$.cpfMascarado").value("***.***.***-35")).andExpect(jsonPath("$.cpf").doesNotExist());

        // Renovação com rotação do refresh token; reutilização é rejeitada
        String refresh = login.get("refreshToken").asText();
        postJson("/api/auth/renovar", null, Map.of("refreshToken", refresh)).andExpect(status().isOk());
        postJson("/api/auth/renovar", null, Map.of("refreshToken", refresh)).andExpect(status().isUnauthorized());
        // CPF nunca é armazenado em texto puro
        Integer emClaro = jdbc.queryForObject("select count(*) from usuarios where cpf_cifrado like '%11144477735%' or cpf_hash = '11144477735'", Integer.class);
        assertThat(emClaro).isZero();
    }

    @Test
    void validacaoDeEntradaRetornaCampos() throws Exception {
        postJson("/api/auth/cadastro", null, Map.of("nome", "A", "cpf", "x", "email", "invalido", "senha", "1", "aceiteTermos", true))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campos.email").exists()).andExpect(jsonPath("$.campos.cpf").exists());
    }

    @Test
    void consultasPublicasSemLogin() throws Exception {
        get("/api/publico/materiais", null).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(9)));
        get("/api/publico/pontos", null).andExpect(status().isOk());
        get("/api/publico/coleta/programacao", null).andExpect(status().isOk());
        get("/api/publico/onde-descartar?termo=pilha", null).andExpect(status().isOk()).andExpect(jsonPath("$.materiais[0].codigo").value("PILHAS"));
    }

    @Test
    void rbacAplicadoPorPerfil() throws Exception {
        String cidadao = token(criarCidadao());
        String operador = token(criarFuncionario(Perfil.OPERADOR_COLETA));
        String campanhas = token(criarFuncionario(Perfil.GESTOR_CAMPANHAS));
        String admin = token(criarFuncionario(Perfil.ADMIN));

        get("/api/me", null).andExpect(status().isUnauthorized());
        get("/api/admin/dashboard", cidadao).andExpect(status().isForbidden());
        get("/api/admin/funcionarios", operador).andExpect(status().isForbidden());
        get("/api/admin/entregas", operador).andExpect(status().isForbidden());
        get("/api/admin/coleta/rotas", operador).andExpect(status().isOk());
        get("/api/admin/cidadaos", campanhas).andExpect(status().isForbidden());
        postJson("/api/admin/materiais", campanhas, Map.of("codigo", "X" + unico(), "nome", "X", "categoria", "OUTRO", "unidadeMedida", "KG")).andExpect(status().isForbidden());
        get("/api/admin/sistema/auditoria", operador).andExpect(status().isForbidden());
        get("/api/admin/funcionarios", admin).andExpect(status().isOk());
        get("/api/admin/relatorios/cidadaos", operador).andExpect(status().isForbidden());
        // Não existe cadastro público de funcionários
        postJson("/api/admin/funcionarios", cidadao, Map.of("nome", "Hacker", "email", "h@x.local", "setor", "x", "cargo", "x", "perfis", java.util.List.of("ADMIN"), "senha", "Senha12345"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCriaFuncionarioComPerfis() throws Exception {
        String admin = token(criarFuncionario(Perfil.ADMIN));
        String emailFunc = "fiscal" + unico() + "@prefeitura.local";
        postJson("/api/admin/funcionarios", admin, Map.of("nome", "Fiscal Novo", "email", emailFunc, "setor", "Meio Ambiente", "cargo", "Fiscal",
                "perfis", java.util.List.of("FISCAL"), "senha", "Senha12345")).andExpect(status().isOk()).andExpect(jsonPath("$.perfis[0]").value("FISCAL"));
        Usuario f = usuarios.findByEmailIgnoreCase(emailFunc).orElseThrow();
        get("/api/admin/entregas", token(f)).andExpect(status().isOk());
        Integer aud = jdbc.queryForObject("select count(*) from auditoria where entidade = 'funcionarios' and detalhes like ?", Integer.class, "%" + emailFunc + "%");
        assertThat(aud).isEqualTo(1);
    }
}
