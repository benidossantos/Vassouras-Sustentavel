package br.vassouras.sustentavel.web;

import br.vassouras.sustentavel.comum.Pagina;
import br.vassouras.sustentavel.dominio.Usuario;
import br.vassouras.sustentavel.dto.AdminDtos.*;
import br.vassouras.sustentavel.dto.EntregaDtos.EntregaDto;
import br.vassouras.sustentavel.seguranca.Permissoes;
import br.vassouras.sustentavel.seguranca.UsuarioAutenticado;
import br.vassouras.sustentavel.servico.EntregaService;
import br.vassouras.sustentavel.servico.UsuarioService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin - Usuários e funcionários")
public class AdminUsuariosController {
    private final UsuarioService usuarios;
    private final EntregaService entregas;

    public AdminUsuariosController(UsuarioService usuarios, EntregaService entregas) {
        this.usuarios = usuarios;
        this.entregas = entregas;
    }

    @GetMapping("/cidadaos") @PreAuthorize(Permissoes.CIDADAOS)
    public Pagina<CidadaoAdminDto> cidadaos(@RequestParam(required = false) String texto, @RequestParam(required = false) Long bairroId,
                                            @RequestParam(required = false) Usuario.Status status, @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return usuarios.listarCidadaos(texto, bairroId, status, pagina, tamanho);
    }

    @GetMapping("/cidadaos/{id}") @PreAuthorize(Permissoes.CIDADAOS)
    public CidadaoAdminDto cidadao(@PathVariable Long id) { return usuarios.cidadao(id); }

    @GetMapping("/cidadaos/{id}/entregas") @PreAuthorize(Permissoes.CIDADAOS)
    public Pagina<EntregaDto> entregasCidadao(@PathVariable Long id, @RequestParam(defaultValue = "0") int pagina) { return entregas.minhas(id, pagina, 20); }

    @PatchMapping("/usuarios/{id}/status") @PreAuthorize(Permissoes.CIDADAOS)
    public void status(@PathVariable Long id, @Valid @RequestBody StatusRequest r) { usuarios.alterarStatus(id, r.status(), r.motivo()); }

    @PostMapping("/cidadaos/{id}/desbloquear-entregas") @PreAuthorize(Permissoes.CIDADAOS)
    public void desbloquear(@PathVariable Long id) { usuarios.desbloquearEntregas(id); }

    @GetMapping("/funcionarios") @PreAuthorize(Permissoes.ADMIN)
    public Pagina<FuncionarioDto> funcionarios(@RequestParam(required = false) String texto, @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return usuarios.listarFuncionarios(texto, pagina, tamanho);
    }

    @GetMapping("/funcionarios/ativos") @PreAuthorize(Permissoes.FUNCIONARIO)
    public List<FuncionarioDto> funcionariosAtivos() { return usuarios.todosFuncionariosAtivos(); }

    @PostMapping("/funcionarios") @PreAuthorize(Permissoes.ADMIN)
    public FuncionarioDto criar(@Valid @RequestBody FuncionarioRequest r) { return usuarios.salvarFuncionario(null, r, UsuarioAutenticado.id()); }

    @PutMapping("/funcionarios/{id}") @PreAuthorize(Permissoes.ADMIN)
    public FuncionarioDto editar(@PathVariable Long id, @Valid @RequestBody FuncionarioRequest r) { return usuarios.salvarFuncionario(id, r, UsuarioAutenticado.id()); }
}
