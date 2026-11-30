package br.vassouras.sustentavel.web;

import br.vassouras.sustentavel.dominio.Anexo;
import br.vassouras.sustentavel.dominio.Perfil;
import br.vassouras.sustentavel.seguranca.UsuarioAutenticado;
import br.vassouras.sustentavel.servico.ArquivoService;
import br.vassouras.sustentavel.servico.SolicitacaoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

/** Download protegido de anexos: somente o autor da solicitação ou funcionários autorizados. */
@RestController
@RequestMapping("/api/arquivos")
@Tag(name = "Arquivos")
public class ArquivoController {
    private static final Set<String> FUNCIONARIOS_AUTORIZADOS = Set.of(Perfil.ADMIN, Perfil.GESTOR_AMBIENTAL, Perfil.FISCAL, Perfil.OPERADOR_COLETA);
    private final SolicitacaoService solicitacoes;
    private final ArquivoService arquivos;

    public ArquivoController(SolicitacaoService solicitacoes, ArquivoService arquivos) {
        this.solicitacoes = solicitacoes;
        this.arquivos = arquivos;
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> baixar(@PathVariable Long id) {
        boolean func = UsuarioAutenticado.perfis().stream().anyMatch(FUNCIONARIOS_AUTORIZADOS::contains);
        Anexo a = solicitacoes.anexoAutorizado(id, UsuarioAutenticado.id(), func);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(a.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(a.getNomeOriginal()).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(arquivos.ler(a));
    }
}
