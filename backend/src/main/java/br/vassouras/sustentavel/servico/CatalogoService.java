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

import java.util.*;

/** Bairros, materiais e pontos de entrega (cadastros ambientais). */
@Service
public class CatalogoService {
    private final BairroRepository bairros;
    private final MaterialRepository materiais;
    private final PontoEntregaRepository pontos;
    private final AuditoriaService auditoria;

    public CatalogoService(BairroRepository bairros, MaterialRepository materiais, PontoEntregaRepository pontos, AuditoriaService auditoria) {
        this.bairros = bairros;
        this.materiais = materiais;
        this.pontos = pontos;
        this.auditoria = auditoria;
    }

    // ---------------- Consultas públicas ----------------

    @Transactional(readOnly = true)
    public List<BairroDto> bairrosAtivos() {
        return bairros.findAllByAtivoTrueOrderByNome().stream().map(BairroDto::de).toList();
    }

    @Transactional(readOnly = true)
    public List<MaterialDto> materiaisAtivos(String categoria) {
        return materiais.findAllByAtivoTrueOrderByNome().stream()
                .filter(m -> Textos.vazio(categoria) || m.getCategoria().name().equals(categoria))
                .map(MaterialDto::de).toList();
    }

    @Transactional(readOnly = true)
    public MaterialDto material(Long id) {
        return materiais.findById(id).filter(Material::isAtivo).map(MaterialDto::de).orElseThrow(() -> new NaoEncontradoException("Material não encontrado"));
    }

    /** Pontos públicos (inclui inativos para que o cidadão veja a situação), filtrando por bairro, material, categoria e texto. */
    @Transactional(readOnly = true)
    public List<PontoPublicoDto> pontosPublicos(Long bairroId, Long materialId, String categoria, String texto, boolean somenteAtivos) {
        Specification<PontoEntrega> spec = Especificacoes.<PontoEntrega>igual("bairro.id", bairroId)
                .and(Especificacoes.contem(texto, "nome", "endereco", "bairro.nome"));
        if (somenteAtivos) spec = spec.and(Especificacoes.igual("status", PontoEntrega.Status.ATIVO));
        return pontos.findAll(spec, Sort.by("nome")).stream()
                .filter(p -> materialId == null || p.aceitaMaterial(materialId))
                .filter(p -> Textos.vazio(categoria) || p.getMateriais().stream().anyMatch(m -> m.isAtivo() && m.getCategoria().name().equals(categoria)))
                .map(PontoPublicoDto::de).toList();
    }

    @Transactional(readOnly = true)
    public PontoPublicoDto pontoPublico(Long id) {
        return pontos.findById(id).map(PontoPublicoDto::de).orElseThrow(() -> new NaoEncontradoException("Ponto não encontrado"));
    }

    /** Busca "Onde descartar?": encontra materiais pelo nome/palavras-chave e os pontos que oficialmente os recebem. */
    @Transactional(readOnly = true)
    public ResultadoBusca buscar(String termo, String categoria, Long bairroId) {
        String t = Textos.semAcento(termo == null ? "" : termo.trim()).toLowerCase(Locale.ROOT);
        List<Material> encontrados = materiais.findAllByAtivoTrueOrderByNome().stream()
                .filter(m -> Textos.vazio(categoria) || m.getCategoria().name().equals(categoria))
                .filter(m -> t.isEmpty() || corresponde(m, t))
                .toList();
        Set<Long> ids = new HashSet<>();
        encontrados.forEach(m -> ids.add(m.getId()));
        List<PontoPublicoDto> ps = pontos.findAll(Especificacoes.<PontoEntrega>igual("bairro.id", bairroId), Sort.by("nome")).stream()
                .filter(p -> p.getMateriais().stream().anyMatch(m -> m.isAtivo() && ids.contains(m.getId())))
                .map(PontoPublicoDto::de).toList();
        return new ResultadoBusca(encontrados.stream().map(MaterialDto::de).toList(), ps);
    }

    private static boolean corresponde(Material m, String termo) {
        String alvo = Textos.semAcento((m.getNome() + " " + Objects.toString(m.getPalavrasChave(), "") + " " + Objects.toString(m.getDescricao(), ""))).toLowerCase(Locale.ROOT);
        for (String parte : termo.split("\\s+")) {
            if (parte.length() < 2) continue;
            String raiz = parte.length() > 4 && parte.endsWith("s") ? parte.substring(0, parte.length() - 1) : parte;
            if (!alvo.contains(raiz)) return false;
        }
        return true;
    }

    // ---------------- Bairros (admin) ----------------

    @Transactional(readOnly = true)
    public Pagina<BairroDto> listarBairros(String texto, int pagina, int tamanho) {
        return Pagina.de(bairros.findAll(Especificacoes.contem(texto, "nome", "codigo", "regiao"), PageRequest.of(pagina, Math.min(tamanho, 200), Sort.by("nome"))), BairroDto::de);
    }

    @Transactional
    public BairroDto salvarBairro(Long id, BairroRequest r) {
        Bairro b = id == null ? new Bairro() : bairros.findById(id).orElseThrow(() -> new NaoEncontradoException("Bairro não encontrado"));
        bairros.findByCodigo(r.codigo().trim()).filter(x -> !x.getId().equals(id)).ifPresent(x -> { throw new ConflitoException("Já existe bairro com o código " + r.codigo()); });
        b.setCodigo(r.codigo().trim());
        b.setNome(r.nome().trim());
        b.setRegiao(r.regiao());
        b.setZona(r.zona() == null ? "URBANA" : r.zona());
        b.setLatitude(r.latitude());
        b.setLongitude(r.longitude());
        b.setAtivo(r.ativo() == null || r.ativo());
        bairros.save(b);
        auditoria.registrar(id == null ? "CRIAR" : "EDITAR", "bairros", b.getId(), b.getCodigo());
        return BairroDto.de(b);
    }

    // ---------------- Materiais (admin) ----------------

    @Transactional(readOnly = true)
    public Pagina<MaterialDto> listarMateriais(String texto, String categoria, Boolean ativo, int pagina, int tamanho) {
        Specification<Material> spec = Especificacoes.<Material>contem(texto, "nome", "codigo", "palavrasChave")
                .and(Especificacoes.igual("ativo", ativo))
                .and(Textos.vazio(categoria) ? Especificacoes.vazia() : Especificacoes.igual("categoria", Material.Categoria.valueOf(categoria)));
        return Pagina.de(materiais.findAll(spec, PageRequest.of(pagina, Math.min(tamanho, 200), Sort.by("nome"))), MaterialDto::de);
    }

    @Transactional
    public MaterialDto salvarMaterial(Long id, MaterialRequest r) {
        Material m = id == null ? new Material() : materiais.findById(id).orElseThrow(() -> new NaoEncontradoException("Material não encontrado"));
        materiais.findByCodigo(r.codigo().trim()).filter(x -> !x.getId().equals(id)).ifPresent(x -> { throw new ConflitoException("Já existe material com o código " + r.codigo()); });
        m.setCodigo(r.codigo().trim());
        m.setNome(r.nome().trim());
        m.setCategoria(r.categoria());
        m.setDescricao(r.descricao());
        m.setOrientacoesDescarte(r.orientacoesDescarte());
        m.setUnidadeMedida(r.unidadeMedida());
        m.setPalavrasChave(r.palavrasChave());
        m.setAtivo(r.ativo() == null || r.ativo());
        materiais.save(m);
        auditoria.registrar(id == null ? "CRIAR" : "EDITAR", "materiais", m.getId(), m.getCodigo());
        return MaterialDto.de(m);
    }

    @Transactional
    public void alterarStatusMaterial(Long id, boolean ativo) {
        Material m = materiais.findById(id).orElseThrow(() -> new NaoEncontradoException("Material não encontrado"));
        m.setAtivo(ativo);
        auditoria.registrar(ativo ? "ATIVAR" : "DESATIVAR", "materiais", id, m.getCodigo());
    }

    // ---------------- Pontos (admin) ----------------

    @Transactional(readOnly = true)
    public Pagina<PontoAdminDto> listarPontos(String texto, Long bairroId, PontoEntrega.Status status, int pagina, int tamanho) {
        Specification<PontoEntrega> spec = Especificacoes.<PontoEntrega>contem(texto, "nome", "codigo", "endereco")
                .and(Especificacoes.igual("bairro.id", bairroId)).and(Especificacoes.igual("status", status));
        return Pagina.de(pontos.findAll(spec, PageRequest.of(pagina, Math.min(tamanho, 200), Sort.by("nome"))), PontoAdminDto::de);
    }

    @Transactional(readOnly = true)
    public PontoAdminDto pontoAdmin(Long id) {
        return pontos.findById(id).map(PontoAdminDto::de).orElseThrow(() -> new NaoEncontradoException("Ponto não encontrado"));
    }

    @Transactional
    public PontoAdminDto salvarPonto(Long id, PontoRequest r) {
        PontoEntrega p = id == null ? new PontoEntrega() : pontos.findById(id).orElseThrow(() -> new NaoEncontradoException("Ponto não encontrado"));
        pontos.findByCodigo(r.codigo().trim()).filter(x -> !x.getId().equals(id)).ifPresent(x -> { throw new ConflitoException("Já existe ponto com o código " + r.codigo()); });
        String antes = id == null ? null : resumo(p);
        p.setCodigo(r.codigo().trim());
        p.setNome(r.nome().trim());
        p.setTipo(r.tipo());
        p.setDescricao(r.descricao());
        p.setEndereco(r.endereco().trim());
        p.setBairro(bairros.findById(r.bairroId()).orElseThrow(() -> new NegocioException("Bairro inválido")));
        p.setLatitude(r.latitude());
        p.setLongitude(r.longitude());
        p.setRaioMetros(r.raioMetros());
        p.setHorarioFuncionamento(r.horarioFuncionamento());
        p.setTelefone(r.telefone());
        p.setResponsavel(r.responsavel());
        p.setModoValidacao(r.modoValidacao());
        p.setAceitaRegistro(r.aceitaRegistro() == null || r.aceitaRegistro());
        p.setStatus(r.status());
        Set<Material> ms = new HashSet<>(materiais.findAllById(r.materialIds()));
        if (ms.size() != new HashSet<>(r.materialIds()).size()) throw new NegocioException("Um ou mais materiais informados não existem.");
        p.getMateriais().clear();
        p.getMateriais().addAll(ms);
        if (p.getQrToken() == null) p.setQrToken(CriptografiaService.tokenAleatorio());
        pontos.save(p);
        auditoria.registrar(id == null ? "CRIAR" : "EDITAR", "pontos_entrega", p.getId(),
                id == null ? resumo(p) : "antes: " + antes + " | depois: " + resumo(p));
        return PontoAdminDto.de(p);
    }

    private static String resumo(PontoEntrega p) {
        return "codigo=" + p.getCodigo() + ", nome=" + p.getNome() + ", status=" + p.getStatus() + ", raio=" + p.getRaioMetros()
                + ", lat=" + p.getLatitude() + ", lon=" + p.getLongitude() + ", validacao=" + p.getModoValidacao()
                + ", materiais=" + p.getMateriais().stream().map(Material::getCodigo).sorted().toList();
    }

    @Transactional
    public void alterarStatusPonto(Long id, PontoEntrega.Status status) {
        PontoEntrega p = pontos.findById(id).orElseThrow(() -> new NaoEncontradoException("Ponto não encontrado"));
        p.setStatus(status);
        auditoria.registrar("ALTERAR_STATUS", "pontos_entrega", id, "status=" + status);
    }

    /** Gera um novo identificador de QR Code, invalidando os QR Codes impressos anteriormente. */
    @Transactional
    public void regenerarQr(Long id) {
        PontoEntrega p = pontos.findById(id).orElseThrow(() -> new NaoEncontradoException("Ponto não encontrado"));
        p.setQrToken(CriptografiaService.tokenAleatorio());
        auditoria.registrar("REGENERAR_QR", "pontos_entrega", id, p.getCodigo());
    }

    @Transactional(readOnly = true)
    public PontoEntrega entidadePonto(Long id) {
        return pontos.findById(id).orElseThrow(() -> new NaoEncontradoException("Ponto não encontrado"));
    }
}
