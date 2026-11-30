package br.vassouras.sustentavel.web;

import br.vassouras.sustentavel.comum.Pagina;
import br.vassouras.sustentavel.dto.CatalogoDtos.*;
import br.vassouras.sustentavel.dto.ConteudoDtos.*;
import br.vassouras.sustentavel.dto.PontuacaoDtos.*;
import br.vassouras.sustentavel.servico.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Consultas públicas: não exigem cadastro. */
@RestController
@RequestMapping("/api/publico")
@Tag(name = "Consultas públicas")
public class PublicoController {
    private final CatalogoService catalogo;
    private final ColetaService coleta;
    private final ConteudoService conteudo;
    private final RecompensaService recompensas;
    private final EntregaService entregas;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    public PublicoController(CatalogoService catalogo, ColetaService coleta, ConteudoService conteudo, RecompensaService recompensas,
                             EntregaService entregas, org.springframework.jdbc.core.JdbcTemplate jdbc) {
        this.catalogo = catalogo;
        this.coleta = coleta;
        this.conteudo = conteudo;
        this.recompensas = recompensas;
        this.entregas = entregas;
        this.jdbc = jdbc;
    }

    @GetMapping("/bairros")
    public List<BairroDto> bairros() {
        return catalogo.bairrosAtivos();
    }

    @GetMapping("/materiais")
    public List<MaterialDto> materiais(@RequestParam(required = false) String categoria) {
        return catalogo.materiaisAtivos(categoria);
    }

    @GetMapping("/materiais/{id}")
    public MaterialDto material(@PathVariable Long id) {
        return catalogo.material(id);
    }

    @GetMapping("/onde-descartar")
    @Operation(summary = "Busca de materiais e dos pontos que oficialmente os recebem")
    public ResultadoBusca buscar(@RequestParam(required = false) String termo, @RequestParam(required = false) String categoria,
                                 @RequestParam(required = false) Long bairroId) {
        return catalogo.buscar(termo, categoria, bairroId);
    }

    @GetMapping("/pontos")
    public List<PontoPublicoDto> pontos(@RequestParam(required = false) Long bairroId, @RequestParam(required = false) Long materialId,
                                        @RequestParam(required = false) String categoria, @RequestParam(required = false) String texto,
                                        @RequestParam(defaultValue = "false") boolean somenteAtivos) {
        return catalogo.pontosPublicos(bairroId, materialId, categoria, texto, somenteAtivos);
    }

    @GetMapping("/pontos/{id}")
    public PontoPublicoDto ponto(@PathVariable Long id) {
        return catalogo.pontoPublico(id);
    }

    @GetMapping("/pontos/qr")
    @Operation(summary = "Identifica o ponto a partir do conteúdo do QR Code (não concede pontos)")
    public PontoPublicoDto pontoPorQr(@RequestParam String codigo) {
        return entregas.identificarPonto(codigo);
    }

    @GetMapping("/coleta/programacao")
    public List<ProgramacaoPublicaDto> programacao(@RequestParam(required = false) Long bairroId) {
        return coleta.programacaoPublica(bairroId);
    }

    @GetMapping("/coleta/comunicados")
    public List<ComunicadoDto> comunicados() {
        return coleta.comunicadosVigentes();
    }

    @GetMapping("/noticias")
    public Pagina<NoticiaDto> noticias(@RequestParam(required = false) String categoria, @RequestParam(defaultValue = "0") int pagina,
                                       @RequestParam(defaultValue = "9") int tamanho) {
        return conteudo.noticiasPublicadas(categoria, pagina, tamanho);
    }

    @GetMapping("/noticias/{slug}")
    public NoticiaDto noticia(@PathVariable String slug) {
        return conteudo.noticiaPublica(slug);
    }

    @GetMapping("/campanhas")
    public List<CampanhaDto> campanhas() {
        return conteudo.campanhasPublicas();
    }

    @GetMapping("/campanhas/{slug}")
    public CampanhaDto campanha(@PathVariable String slug) {
        return conteudo.campanhaPublica(slug);
    }

    @GetMapping("/recompensas")
    public List<RecompensaDto> recompensas() {
        return recompensas.recompensas(true);
    }

    @GetMapping("/regras-pontuacao")
    public List<RegraDto> regras() {
        return recompensas.regrasPublicas();
    }

    /** Números agregados e públicos (sem dados pessoais) para a página inicial. */
    @GetMapping("/indicadores")
    public ResponseEntity<Map<String, Object>> indicadores() {
        Map<String, Object> m = jdbc.queryForMap("select (select count(*) from pontos_entrega where status = 'ATIVO') pontos_ativos, " +
                "(select count(*) from materiais where ativo) materiais, (select count(*) from usuarios where tipo = 'CIDADAO' and status = 'ATIVO') cidadaos, " +
                "(select count(*) from entregas where status = 'APROVADA') entregas_aprovadas, " +
                "(select count(distinct rb.bairro_id) from rota_bairros rb join rotas r on r.id = rb.rota_id where r.ativo) bairros_com_coleta");
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(60, TimeUnit.SECONDS)).body(m);
    }
}
