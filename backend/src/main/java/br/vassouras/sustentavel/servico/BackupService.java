package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.comum.NaoEncontradoException;
import br.vassouras.sustentavel.comum.NegocioException;
import br.vassouras.sustentavel.config.AppProperties;
import br.vassouras.sustentavel.dto.AdminDtos.BackupDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/** Backup completo do PostgreSQL em formato custom (.dump), restaurável com pg_restore. */
@Service
public class BackupService {
    private static final Logger log = LoggerFactory.getLogger(BackupService.class);
    private final AppProperties.Backup cfg;
    private final AuditoriaService auditoria;

    public BackupService(AppProperties props, AuditoriaService auditoria) {
        this.cfg = props.getBackup();
        this.auditoria = auditoria;
    }

    private Path diretorio() throws IOException {
        Path d = Path.of(cfg.getDiretorio()).toAbsolutePath().normalize();
        Files.createDirectories(d);
        return d;
    }

    @Transactional
    public BackupDto gerar() {
        try {
            String nome = "vassouras-" + LocalDateTime.now(PontuacaoService.FUSO).format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".dump";
            Path destino = diretorio().resolve(nome);
            ProcessBuilder pb = new ProcessBuilder(cfg.getPgDump(), "-Fc", "--no-owner", "-h", cfg.getHost(), "-p", String.valueOf(cfg.getPorta()),
                    "-U", cfg.getUsuario(), "-d", cfg.getBanco(), "-f", destino.toString());
            pb.environment().put("PGPASSWORD", cfg.getSenha());
            pb.redirectErrorStream(true);
            Process p = pb.start();
            String saida = new String(p.getInputStream().readAllBytes());
            if (!p.waitFor(10, TimeUnit.MINUTES) || p.exitValue() != 0) {
                log.error("pg_dump falhou: {}", saida);
                Files.deleteIfExists(destino);
                throw new NegocioException("BACKUP_FALHOU", "Não foi possível gerar o backup. Verifique se o pg_dump está instalado e acessível pelo servidor.");
            }
            auditoria.registrar("GERAR_BACKUP", "sistema", nome, null);
            return new BackupDto(nome, Files.size(destino), Instant.now());
        } catch (IOException e) {
            throw new NegocioException("BACKUP_FALHOU", "pg_dump não encontrado no servidor. Consulte docs/BACKUP.md.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NegocioException("BACKUP_FALHOU", "Backup interrompido.");
        }
    }

    public List<BackupDto> listar() {
        try (Stream<Path> s = Files.list(diretorio())) {
            return s.filter(p -> p.getFileName().toString().endsWith(".dump")).map(p -> {
                try {
                    return new BackupDto(p.getFileName().toString(), Files.size(p), Files.getLastModifiedTime(p).toInstant());
                } catch (IOException e) {
                    return null;
                }
            }).filter(java.util.Objects::nonNull).sorted((a, b) -> b.criadoEm().compareTo(a.criadoEm())).toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    public Path arquivo(String nome) {
        if (!nome.matches("^vassouras-\\d{8}-\\d{6}\\.dump$")) throw new NaoEncontradoException("Backup não encontrado");
        try {
            Path p = diretorio().resolve(nome).normalize();
            if (!Files.exists(p)) throw new NaoEncontradoException("Backup não encontrado");
            return p;
        } catch (IOException e) {
            throw new NaoEncontradoException("Backup não encontrado");
        }
    }
}
