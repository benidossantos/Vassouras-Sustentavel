package br.vassouras.sustentavel.web;

import br.vassouras.sustentavel.dto.AuthDtos.*;
import br.vassouras.sustentavel.seguranca.UsuarioAutenticado;
import br.vassouras.sustentavel.servico.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação", description = "Cadastro de cidadãos, login, confirmação de e-mail e recuperação de senha")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastro público de cidadão (envia e-mail de confirmação)")
    public Mensagem cadastrar(@Valid @RequestBody CadastroCidadaoRequest req) {
        auth.cadastrarCidadao(req);
        return new Mensagem("Cadastro realizado! Enviamos um link de confirmação para o seu e-mail.");
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest req) {
        return auth.login(req);
    }

    @PostMapping("/renovar")
    public TokenResponse renovar(@Valid @RequestBody RefreshRequest req) {
        return auth.renovar(req.refreshToken());
    }

    @PostMapping("/sair")
    public Mensagem sair(@RequestBody(required = false) RefreshRequest req) {
        auth.sair(req == null ? null : req.refreshToken());
        return new Mensagem("Sessão encerrada.");
    }

    @PostMapping("/confirmar-email")
    public Mensagem confirmar(@Valid @RequestBody TokenRequest req) {
        auth.confirmarEmail(req.token());
        return new Mensagem("E-mail confirmado. Você já pode entrar.");
    }

    @PostMapping("/reenviar-confirmacao")
    public Mensagem reenviar(@Valid @RequestBody EmailRequest req) {
        auth.reenviarConfirmacao(req.email());
        return new Mensagem("Se houver um cadastro pendente para este e-mail, enviaremos um novo link.");
    }

    @PostMapping("/esqueci-senha")
    public Mensagem esqueci(@Valid @RequestBody EmailRequest req) {
        auth.solicitarRecuperacao(req.email());
        return new Mensagem("Se o e-mail estiver cadastrado, você receberá as instruções para redefinir a senha.");
    }

    @PostMapping("/redefinir-senha")
    public Mensagem redefinir(@Valid @RequestBody RedefinirSenhaRequest req) {
        auth.redefinirSenha(req.token(), req.novaSenha());
        return new Mensagem("Senha alterada com sucesso.");
    }
}
