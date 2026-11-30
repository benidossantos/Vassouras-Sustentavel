package br.vassouras.sustentavel.dto;

import br.vassouras.sustentavel.dominio.Perfil;
import br.vassouras.sustentavel.dominio.Usuario;
import jakarta.validation.constraints.*;

import java.util.List;

public final class AuthDtos {
    private AuthDtos() {}

    public record CadastroCidadaoRequest(
            @NotBlank(message = "Informe o nome completo") @Size(min = 3, max = 150, message = "Nome deve ter entre 3 e 150 caracteres") String nome,
            @NotBlank(message = "Informe o CPF") @Pattern(regexp = "^\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}$", message = "CPF em formato inválido") String cpf,
            @NotBlank(message = "Informe o e-mail") @Email(message = "E-mail inválido") @Size(max = 180) String email,
            @Pattern(regexp = "^$|^\\(?\\d{2}\\)?\\s?9?\\d{4}-?\\d{4}$", message = "Telefone inválido") String telefone,
            @NotBlank(message = "Informe a senha") @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres") String senha,
            Long bairroId,
            @Size(max = 255) String endereco,
            @NotNull(message = "É necessário aceitar a política de privacidade") Boolean aceiteTermos) {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String senha) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}

    public record EmailRequest(@NotBlank @Email String email) {}

    public record TokenRequest(@NotBlank String token) {}

    public record RedefinirSenhaRequest(@NotBlank String token, @NotBlank @Size(min = 8, max = 72) String novaSenha) {}

    public record AlterarSenhaRequest(@NotBlank String senhaAtual, @NotBlank @Size(min = 8, max = 72) String novaSenha) {}

    public record UsuarioResumo(Long id, String nome, String email, String tipo, List<String> perfis, boolean emailConfirmado) {
        public static UsuarioResumo de(Usuario u) {
            return new UsuarioResumo(u.getId(), u.getNome(), u.getEmail(), u.getTipo().name(),
                    u.getPerfis().stream().map(Perfil::getCodigo).sorted().toList(), u.isEmailConfirmado());
        }
    }

    public record TokenResponse(String tokenAcesso, String refreshToken, long expiraEmSegundos, UsuarioResumo usuario) {}

    public record Mensagem(String mensagem) {}
}
