package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.comum.*;
import br.vassouras.sustentavel.dominio.*;
import br.vassouras.sustentavel.dto.CatalogoDtos.*;
import br.vassouras.sustentavel.repositorio.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ColetaService {
    private final RotaRepository rotas;
    private final ProgramacaoColetaRepository programacoes;
    private final VeiculoRepository veiculos;
    private final EquipeRepository equipes;
    private final ComunicadoColetaRepository comunicados;
    private final RegistroColetaRepository registros;
    private final BairroRepository bairros;
    private final MaterialRepository materiais;
    private final PontoEntregaRepository pontos;
    private final UsuarioRepository usuarios;
    private final AuditoriaService auditoria;

    public ColetaService(RotaRepository rotas, ProgramacaoColetaRepository programacoes, VeiculoRepository veiculos, EquipeRepository equipes,
                         ComunicadoColetaRepository comunicados, RegistroColetaRepository registros, BairroRepository bairros,
                         MaterialRepository materiais, PontoEntregaRepository pontos, UsuarioRepository usuarios, AuditoriaService auditoria) {
        this.rotas = rotas;
        this.programacoes = programacoes;
        this.veiculos = veiculos;
        this.equipes = equipes;
        this.comunicados = comunicados;
        this.registros = registros;
        this.bairros = bairros;
        this.materiais = materiais;
        this.pontos = pontos;
        this.usuarios = usuarios;
        this.auditoria = auditoria;
    }

    // ---------------- Público ----------------
    @Transactional(readOnly = true)
    public List<ProgramacaoPublicaDto> programacaoPublica(Long bairroId) {
        return programacoes.publicas(bairroId).stream().map(ProgramacaoPublicaDto::de).toList();
    }

    @Transactional(readOnly = true)
    public List<ComunicadoDto> comunicadosVigentes() {
        return comunicados.vigentes(LocalDate.now(PontuacaoService.FUSO)).stream().map(ComunicadoDto::de).toList();
    }

    // ---------------- Veículos ----------------
    @Transactional(readOnly = true)
    public List<VeiculoDto> veiculos() {
        return veiculos.findAll(Sort.by("codigo")).stream().map(VeiculoDto::de).toList();
    }

    @Transactional
    public VeiculoDto salvarVeiculo(Long id, VeiculoRequest r) {
        Veiculo v = id == null ? new Veiculo() : veiculos.findById(id).orElseThrow(() -> new NaoEncontradoException("Veículo não encontrado"));
        veiculos.findByCodigo(r.codigo()).filter(x -> !x.getId().equals(id)).ifPresent(x -> { throw new ConflitoException("Código de veículo já utilizado"); });
        v.setCodigo(r.codigo().trim());
        v.setPlaca(r.placa().toUpperCase().replace("-", ""));
        v.setModelo(r.modelo());
        v.setTipo(r.tipo());
        v.setCapacidadeKg(r.capacidadeKg());
        v.setAtivo(r.ativo() == null || r.ativo());
        veiculos.save(v);
        auditoria.registrar(id == null ? "CRIAR" : "EDITAR", "veiculos", v.getId(), v.getCodigo());
        return VeiculoDto.de(v);
    }

    // ---------------- Equipes ----------------
    @Transactional(readOnly = true)
    public List<EquipeDto> equipes() {
        return equipes.findAll(Sort.by("nome")).stream().map(EquipeDto::de).toList();
    }

    @Transactional
    public EquipeDto salvarEquipe(Long id, EquipeRequest r) {
        Equipe e = id == null ? new Equipe() : equipes.findById(id).orElseThrow(() -> new NaoEncontradoException("Equipe não encontrada"));
        equipes.findByCodigo(r.codigo()).filter(x -> !x.getId().equals(id)).ifPresent(x -> { throw new ConflitoException("Código de equipe já utilizado"); });
        e.setCodigo(r.codigo().trim());
        e.setNome(r.nome().trim());
        e.setResponsavel(r.responsavel());
        e.setTelefone(r.telefone());
        e.setQuantidadeMembros(r.quantidadeMembros());
        e.setAtivo(r.ativo() == null || r.ativo());
        equipes.save(e);
        auditoria.registrar(id == null ? "CRIAR" : "EDITAR", "equipes", e.getId(), e.getCodigo());
        return EquipeDto.de(e);
    }

    // ---------------- Rotas ----------------
    @Transactional(readOnly = true)
    public List<RotaDto> rotas() {
        return rotas.findAll(Sort.by("nome")).stream().map(RotaDto::de).toList();
    }

    @Transactional
    public RotaDto salvarRota(Long id, RotaRequest r) {
        Rota rota = id == null ? new Rota() : rotas.findById(id).orElseThrow(() -> new NaoEncontradoException("Rota não encontrada"));
        rotas.findByCodigo(r.codigo()).filter(x -> !x.getId().equals(id)).ifPresent(x -> { throw new ConflitoException("Código de rota já utilizado"); });
        rota.setCodigo(r.codigo().trim());
        rota.setNome(r.nome().trim());
        rota.setDescricao(r.descricao());
        rota.setTipoColeta(r.tipoColeta());
        rota.setAtivo(r.ativo() == null || r.ativo());
        Set<Bairro> bs = new HashSet<>(bairros.findAllById(r.bairroIds()));
        if (bs.size() != new HashSet<>(r.bairroIds()).size()) throw new NegocioException("Um ou mais bairros informados não existem.");
        rota.getBairros().clear();
        rota.getBairros().addAll(bs);
        rotas.save(rota);
        auditoria.registrar(id == null ? "CRIAR" : "EDITAR", "rotas", rota.getId(), rota.getCodigo());
        return RotaDto.de(rota);
    }

    // ---------------- Programações ----------------
    @Transactional(readOnly = true)
    public List<ProgramacaoDto> programacoes(Long rotaId) {
        Specification<ProgramacaoColeta> spec = Especificacoes.igual("rota.id", rotaId);
        return programacoes.findAll(spec, Sort.by("diaSemana", "horaInicio")).stream().map(ProgramacaoDto::de).toList();
    }

    @Transactional
    public ProgramacaoDto salvarProgramacao(Long id, ProgramacaoRequest r) {
        ProgramacaoColeta p = id == null ? new ProgramacaoColeta() : programacoes.findById(id).orElseThrow(() -> new NaoEncontradoException("Programação não encontrada"));
        programacoes.findByCodigo(r.codigo()).filter(x -> !x.getId().equals(id)).ifPresent(x -> { throw new ConflitoException("Código de programação já utilizado"); });
        if (r.horaInicio() != null && r.horaFim() != null && !r.horaFim().isAfter(r.horaInicio())) throw new NegocioException("A hora final deve ser posterior à inicial.");
        if (r.vigenciaInicio() != null && r.vigenciaFim() != null && r.vigenciaFim().isBefore(r.vigenciaInicio())) throw new NegocioException("Vigência final anterior à inicial.");
        String antes = id == null ? null : p.getStatus() + " " + p.getDiaSemana() + " " + p.getHoraInicio();
        p.setCodigo(r.codigo().trim());
        p.setRota(rotas.findById(r.rotaId()).orElseThrow(() -> new NegocioException("Rota inválida")));
        p.setDiaSemana(r.diaSemana().shortValue());
        p.setHoraInicio(r.horaInicio());
        p.setHoraFim(r.horaFim());
        p.setEquipe(r.equipeId() == null ? null : equipes.findById(r.equipeId()).orElseThrow(() -> new NegocioException("Equipe inválida")));
        p.setVeiculo(r.veiculoId() == null ? null : veiculos.findById(r.veiculoId()).orElseThrow(() -> new NegocioException("Veículo inválido")));
        p.setStatus(r.status());
        p.setObservacao(r.observacao());
        p.setVigenciaInicio(r.vigenciaInicio());
        p.setVigenciaFim(r.vigenciaFim());
        Set<Material> ms = new HashSet<>(materiais.findAllById(r.materialIds()));
        if (ms.size() != new HashSet<>(r.materialIds()).size()) throw new NegocioException("Um ou mais materiais informados não existem.");
        p.getMateriais().clear();
        p.getMateriais().addAll(ms);
        programacoes.save(p);
        auditoria.registrar(id == null ? "CRIAR" : "EDITAR", "programacoes_coleta", p.getId(), (antes == null ? "" : "antes: " + antes + " | ") + "depois: " + p.getStatus() + " " + p.getDiaSemana() + " " + p.getHoraInicio());
        return ProgramacaoDto.de(p);
    }

    // ---------------- Comunicados ----------------
    @Transactional(readOnly = true)
    public List<ComunicadoDto> comunicados() {
        return comunicados.findAllByOrderByCriadoEmDesc().stream().map(ComunicadoDto::de).toList();
    }

    @Transactional
    public ComunicadoDto salvarComunicado(Long id, ComunicadoRequest r, Long autorId) {
        ComunicadoColeta c = id == null ? new ComunicadoColeta() : comunicados.findById(id).orElseThrow(() -> new NaoEncontradoException("Comunicado não encontrado"));
        if (r.dataFim() != null && r.dataFim().isBefore(r.dataInicio())) throw new NegocioException("Data final anterior à inicial.");
        c.setTitulo(Textos.limpar(r.titulo(), 200));
        c.setMensagem(Textos.limpar(r.mensagem(), 5000));
        c.setRota(r.rotaId() == null ? null : rotas.findById(r.rotaId()).orElseThrow(() -> new NegocioException("Rota inválida")));
        c.setBairro(r.bairroId() == null ? null : bairros.findById(r.bairroId()).orElseThrow(() -> new NegocioException("Bairro inválido")));
        c.setDataInicio(r.dataInicio());
        c.setDataFim(r.dataFim());
        c.setAtivo(r.ativo() == null || r.ativo());
        if (id == null) c.setCriadoPor(usuarios.getReferenceById(autorId));
        comunicados.save(c);
        auditoria.registrar(id == null ? "CRIAR" : "EDITAR", "comunicados_coleta", c.getId(), c.getTitulo());
        return ComunicadoDto.de(c);
    }

    // ---------------- Registros de coleta / pesagem histórica ----------------
    @Transactional(readOnly = true)
    public Pagina<RegistroColetaDto> registros(LocalDate inicio, LocalDate fim, Long bairroId, Long materialId, Long rotaId, int pagina, int tamanho) {
        Specification<RegistroColeta> spec = Especificacoes.<RegistroColeta>igual("bairro.id", bairroId)
                .and(Especificacoes.igual("material.id", materialId)).and(Especificacoes.igual("rota.id", rotaId));
        if (inicio != null) spec = spec.and((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("dataColeta"), inicio));
        if (fim != null) spec = spec.and((root, q, cb) -> cb.lessThanOrEqualTo(root.get("dataColeta"), fim));
        return Pagina.de(registros.findAll(spec, PageRequest.of(pagina, Math.min(tamanho, 200), Sort.by(Sort.Direction.DESC, "dataColeta"))), RegistroColetaDto::de);
    }

    @Transactional
    public RegistroColetaDto registrarColeta(RegistroColetaRequest r) {
        RegistroColeta rc = new RegistroColeta();
        rc.setCodigo("RC-" + Instant.now().atOffset(ZoneOffset.UTC).toLocalDate() + "-" + Textos.codigoAleatorio(8));
        rc.setDataColeta(r.dataColeta());
        rc.setRota(r.rotaId() == null ? null : rotas.findById(r.rotaId()).orElseThrow(() -> new NegocioException("Rota inválida")));
        rc.setBairro(r.bairroId() == null ? null : bairros.findById(r.bairroId()).orElseThrow(() -> new NegocioException("Bairro inválido")));
        rc.setPonto(r.pontoId() == null ? null : pontos.findById(r.pontoId()).orElseThrow(() -> new NegocioException("Ponto inválido")));
        rc.setMaterial(materiais.findById(r.materialId()).orElseThrow(() -> new NegocioException("Material inválido")));
        rc.setQuantidade(r.quantidade());
        rc.setTipoQuantidade(r.tipoQuantidade());
        rc.setOrigem("MANUAL");
        rc.setObservacao(r.observacao());
        registros.save(rc);
        auditoria.registrar("CRIAR", "registros_coleta", rc.getId(), rc.getCodigo());
        return RegistroColetaDto.de(rc);
    }
}
