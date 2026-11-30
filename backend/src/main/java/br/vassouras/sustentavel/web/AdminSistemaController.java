package br.vassouras.sustentavel.web;

import br.vassouras.sustentavel.comum.Especificacoes;
import br.vassouras.sustentavel.comum.Pagina;
import br.vassouras.sustentavel.dominio.Auditoria;
import br.vassouras.sustentavel.dto.AdminDtos.*;
import br.vassouras.sustentavel.repositorio.AuditoriaRepository;
import br.vassouras.sustentavel.seguranca.Permissoes;
import br.vassouras.sustentavel.servico.BackupService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.util.List;

@RestController
@RequestMapping("/api/admin/sistema")
@Tag(name = "Admin - Sistema (auditoria e backup)")
@PreAuthorize(Permissoes.ADMIN)
public class AdminSistemaController {
    private final AuditoriaRepository auditoria;
    private final BackupService backup;

    public AdminSistemaController(AuditoriaRepository auditoria, BackupService backup) {
        this.auditoria = auditoria;
        this.backup = backup;
    }

    @GetMapping("/auditoria")
    public Pagina<AuditoriaDto> auditoria(@RequestParam(required = false) String entidade, @RequestParam(required = false) String acao,
                                          @RequestParam(required = false) String texto, @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "50") int tamanho) {
        var spec = Especificacoes.<Auditoria>igual("entidade", entidade).and(Especificacoes.igual("acao", acao))
                .and(Especificacoes.contem(texto, "usuarioEmail", "detalhes", "entidadeId"));
        return Pagina.de(auditoria.findAll(spec, PageRequest.of(pagina, Math.min(tamanho, 200), Sort.by(Sort.Direction.DESC, "criadoEm"))), AuditoriaDto::de);
    }

    @PostMapping("/backups")
    public BackupDto gerarBackup() {
        return backup.gerar();
    }

    @GetMapping("/backups")
    public List<BackupDto> backups() {
        return backup.listar();
    }

    @GetMapping("/backups/{nome}")
    public ResponseEntity<Resource> baixar(@PathVariable String nome) {
        Path p = backup.arquivo(nome);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nome).build().toString())
                .body(new FileSystemResource(p));
    }
}
