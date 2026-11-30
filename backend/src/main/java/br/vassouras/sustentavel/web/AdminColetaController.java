package br.vassouras.sustentavel.web;

import br.vassouras.sustentavel.comum.Pagina;
import br.vassouras.sustentavel.dto.CatalogoDtos.*;
import br.vassouras.sustentavel.seguranca.Permissoes;
import br.vassouras.sustentavel.seguranca.UsuarioAutenticado;
import br.vassouras.sustentavel.servico.ColetaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/coleta")
@Tag(name = "Admin - Coleta seletiva")
@PreAuthorize(Permissoes.COLETA)
public class AdminColetaController {
    private final ColetaService coleta;

    public AdminColetaController(ColetaService coleta) {
        this.coleta = coleta;
    }

    @GetMapping("/veiculos") public List<VeiculoDto> veiculos() { return coleta.veiculos(); }
    @PostMapping("/veiculos") public VeiculoDto criarVeiculo(@Valid @RequestBody VeiculoRequest r) { return coleta.salvarVeiculo(null, r); }
    @PutMapping("/veiculos/{id}") public VeiculoDto editarVeiculo(@PathVariable Long id, @Valid @RequestBody VeiculoRequest r) { return coleta.salvarVeiculo(id, r); }

    @GetMapping("/equipes") public List<EquipeDto> equipes() { return coleta.equipes(); }
    @PostMapping("/equipes") public EquipeDto criarEquipe(@Valid @RequestBody EquipeRequest r) { return coleta.salvarEquipe(null, r); }
    @PutMapping("/equipes/{id}") public EquipeDto editarEquipe(@PathVariable Long id, @Valid @RequestBody EquipeRequest r) { return coleta.salvarEquipe(id, r); }

    @GetMapping("/rotas") public List<RotaDto> rotas() { return coleta.rotas(); }
    @PostMapping("/rotas") public RotaDto criarRota(@Valid @RequestBody RotaRequest r) { return coleta.salvarRota(null, r); }
    @PutMapping("/rotas/{id}") public RotaDto editarRota(@PathVariable Long id, @Valid @RequestBody RotaRequest r) { return coleta.salvarRota(id, r); }

    @GetMapping("/programacoes") public List<ProgramacaoDto> programacoes(@RequestParam(required = false) Long rotaId) { return coleta.programacoes(rotaId); }
    @PostMapping("/programacoes") public ProgramacaoDto criarProgramacao(@Valid @RequestBody ProgramacaoRequest r) { return coleta.salvarProgramacao(null, r); }
    @PutMapping("/programacoes/{id}") public ProgramacaoDto editarProgramacao(@PathVariable Long id, @Valid @RequestBody ProgramacaoRequest r) { return coleta.salvarProgramacao(id, r); }

    @GetMapping("/comunicados") public List<ComunicadoDto> comunicados() { return coleta.comunicados(); }
    @PostMapping("/comunicados") public ComunicadoDto criarComunicado(@Valid @RequestBody ComunicadoRequest r) { return coleta.salvarComunicado(null, r, UsuarioAutenticado.id()); }
    @PutMapping("/comunicados/{id}") public ComunicadoDto editarComunicado(@PathVariable Long id, @Valid @RequestBody ComunicadoRequest r) { return coleta.salvarComunicado(id, r, UsuarioAutenticado.id()); }

    @GetMapping("/registros")
    public Pagina<RegistroColetaDto> registros(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
                                               @RequestParam(required = false) Long bairroId, @RequestParam(required = false) Long materialId,
                                               @RequestParam(required = false) Long rotaId, @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "50") int tamanho) {
        return coleta.registros(inicio, fim, bairroId, materialId, rotaId, pagina, tamanho);
    }

    @PostMapping("/registros") public RegistroColetaDto registrar(@Valid @RequestBody RegistroColetaRequest r) { return coleta.registrarColeta(r); }
}
