package br.vassouras.sustentavel.dto;

import br.vassouras.sustentavel.dominio.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class AdminDtos {
    private AdminDtos() {}

    public record FuncionarioDto(Long id, Long usuarioId, String nome, String email, String matricula, String setor, String cargo,
                                 List<String> perfis, String status, Instant ultimoAcessoEm, Instant criadoEm) {
        public static FuncionarioDto de(Funcionario f) {
            Usuario u = f.getUsuario();
            return new FuncionarioDto(f.getId(), u.getId(), u.getNome(), u.getEmail(), f.getMatricula(), f.getSetor(), f.getCargo(),
                    u.getPerfis().stream().map(Perfil::getCodigo).sorted().toList(), u.getStatus().name(), u.getUltimoAcessoEm(), f.getCriadoEm());
        }
    }

    public record FuncionarioRequest(@NotBlank @Size(min = 3, max = 150) String nome, @NotBlank @Email @Size(max = 180) String email,
                                     @Size(max = 40) String matricula, @NotBlank @Size(max = 120) String setor, @NotBlank @Size(max = 120) String cargo,
                                     @NotEmpty List<@Pattern(regexp = "ADMIN|GESTOR_AMBIENTAL|OPERADOR_COLETA|FISCAL|GESTOR_CAMPANHAS") String> perfis,
                                     @Size(min = 8, max = 72) String senha, Usuario.Status status) {}

    /** Visão administrativa do cidadão: dados pessoais minimizados (CPF mascarado). */
    public record CidadaoAdminDto(Long id, String nome, String email, String cpfMascarado, String telefone, String bairro, String status,
                                  boolean emailConfirmado, long saldo, Instant entregasBloqueadasAte, Instant ultimoAcessoEm, Instant criadoEm) {}

    public record StatusRequest(@NotNull Usuario.Status status, @Size(max = 500) String motivo) {}

    public record AuditoriaDto(Long id, Long usuarioId, String usuarioEmail, String acao, String entidade, String entidadeId, String detalhes, String ipOrigem, Instant criadoEm) {
        public static AuditoriaDto de(Auditoria a) {
            return new AuditoriaDto(a.getId(), a.getUsuarioId(), a.getUsuarioEmail(), a.getAcao(), a.getEntidade(), a.getEntidadeId(), a.getDetalhes(), a.getIpOrigem(), a.getCriadoEm());
        }
    }

    public record Serie(String rotulo, BigDecimal valor) {}

    public record QuantidadeMaterial(String material, String unidade, BigDecimal declarada, BigDecimal validada, BigDecimal pesada) {}

    public record Dashboard(long cidadaosCadastrados, long usuariosAtivos30d, long entregasRegistradas, long entregasAprovadas,
                            long entregasRecusadas, long entregasPendentes, long entregasSuspeitas, long pontosAtivos, long bairrosAtendidos,
                            long pontosDistribuidos, long pontosResgatados, long participacoesCampanhas, long solicitacoesPendentes,
                            List<QuantidadeMaterial> quantidadePorMaterial, List<Serie> entregasPorMes, List<Serie> pesadoPorMes,
                            List<Serie> entregasPorBairro, List<Serie> entregasPorPonto, Map<String, Object> filtros) {}

    public record ImportacaoDto(Long id, String lote, String tipo, String nomeArquivo, String modo, String status, int totalLinhas,
                                int inseridos, int atualizados, int ignorados, int rejeitados, int conflitos, String mensagem,
                                String responsavel, Instant criadoEm, Instant concluidoEm) {
        public static ImportacaoDto de(Importacao i) {
            return new ImportacaoDto(i.getId(), i.getLote(), i.getTipo(), i.getNomeArquivo(), i.getModo().name(), i.getStatus().name(),
                    i.getTotalLinhas(), i.getInseridos(), i.getAtualizados(), i.getIgnorados(), i.getRejeitados(), i.getConflitos(),
                    i.getMensagem(), i.getResponsavel().getNome(), i.getCriadoEm(), i.getConcluidoEm());
        }
    }

    public record ItemImportacaoDto(Long id, int linha, String chaveNegocio, Map<String, String> dados, String acao, List<String> erros, String resultado) {}

    public record AnaliseImportacao(ImportacaoDto importacao, List<String> colunasArquivo, Map<String, String> mapeamento,
                                    List<ItemImportacaoDto> itens) {}

    public record CampoTemplate(String nome, String descricao, boolean obrigatorio, String exemplo) {}

    public record TemplateDto(String tipo, String titulo, String descricao, String chave, List<CampoTemplate> campos) {}

    public record BackupDto(String arquivo, long tamanhoBytes, Instant criadoEm) {}
}
