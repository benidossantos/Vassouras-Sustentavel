package br.vassouras.sustentavel.dto;

import br.vassouras.sustentavel.dominio.*;
import jakarta.validation.constraints.*;

import java.time.Instant;

public final class CidadaoDtos {
    private CidadaoDtos() {}

    public record MeusDadosDto(Long id, String nome, String email, String cpfMascarado, String telefone, Long bairroId, String bairro,
                               String endereco, boolean emailConfirmado, String tipo, java.util.List<String> perfis, Instant criadoEm) {
        public static MeusDadosDto de(Usuario u) {
            return new MeusDadosDto(u.getId(), u.getNome(), u.getEmail(), u.getCpfMascarado(), u.getTelefone(),
                    u.getBairro() == null ? null : u.getBairro().getId(), u.getBairro() == null ? null : u.getBairro().getNome(),
                    u.getEndereco(), u.isEmailConfirmado(), u.getTipo().name(),
                    u.getPerfis().stream().map(Perfil::getCodigo).sorted().toList(), u.getCriadoEm());
        }
    }

    public record AtualizarDadosRequest(@NotBlank @Size(min = 3, max = 150) String nome,
                                        @Pattern(regexp = "^$|^\\(?\\d{2}\\)?\\s?9?\\d{4}-?\\d{4}$", message = "Telefone inválido") String telefone,
                                        Long bairroId, @Size(max = 255) String endereco) {}

    public record NotificacaoDto(Long id, String titulo, String mensagem, String link, boolean lida, Instant criadoEm) {
        public static NotificacaoDto de(Notificacao n) {
            return new NotificacaoDto(n.getId(), n.getTitulo(), n.getMensagem(), n.getLink(), n.isLida(), n.getCriadoEm());
        }
    }

    public record ResumoCidadao(long saldo, long entregasPendentes, long entregasAprovadas, long entregasRecusadas, long notificacoesNaoLidas) {}
}
