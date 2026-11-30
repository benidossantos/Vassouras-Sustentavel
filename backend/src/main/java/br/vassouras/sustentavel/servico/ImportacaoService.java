package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.comum.*;
import br.vassouras.sustentavel.config.JacksonConfig;
import br.vassouras.sustentavel.dominio.Importacao;
import br.vassouras.sustentavel.dominio.ItemImportacao;
import br.vassouras.sustentavel.dto.AdminDtos.*;
import br.vassouras.sustentavel.importacao.*;
import br.vassouras.sustentavel.repositorio.ImportacaoRepository;
import br.vassouras.sustentavel.repositorio.ItemImportacaoRepository;
import br.vassouras.sustentavel.repositorio.UsuarioRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Importação de planilhas em duas etapas:
 * 1) análise: leitura, mapeamento de colunas, validação e classificação de cada linha em staging (itens_importacao);
 * 2) confirmação: gravação transacional com INSERT ... ON CONFLICT, protegida contra reprocessamento pelo hash do arquivo.
 * Registros nunca são excluídos por ausência na planilha.
 */
@Service
public class ImportacaoService {
    private static final ObjectMapper JSON = JacksonConfig.simples();
    private static final Map<String, Integer> DIAS = Map.of("SEG", 1, "TER", 2, "QUA", 3, "QUI", 4, "SEX", 5, "SAB", 6, "DOM", 7);

    private final NamedParameterJdbcTemplate jdbc;
    private final ImportacaoRepository importacoes;
    private final ItemImportacaoRepository itens;
    private final UsuarioRepository usuarios;
    private final ExportacaoService exportacao;
    private final AuditoriaService auditoria;

    public ImportacaoService(NamedParameterJdbcTemplate jdbc, ImportacaoRepository importacoes, ItemImportacaoRepository itens,
                             UsuarioRepository usuarios, ExportacaoService exportacao, AuditoriaService auditoria) {
        this.jdbc = jdbc;
        this.importacoes = importacoes;
        this.itens = itens;
        this.usuarios = usuarios;
        this.exportacao = exportacao;
        this.auditoria = auditoria;
    }

    public static Template template(String tipo) {
        Template t = Templates.TODOS.get(tipo == null ? "" : tipo.toUpperCase(Locale.ROOT));
        if (t == null) throw new NegocioException("TEMPLATE", "Tipo de planilha inexistente: " + tipo);
        return t;
    }

    public List<TemplateDto> templates() {
        return Templates.TODOS.values().stream().map(t -> new TemplateDto(t.tipo(), t.titulo(), t.descricao(), String.join(" + ", t.chave()),
                t.campos().stream().map(c -> new CampoTemplate(c.nome(), c.descricao(), c.obrigatorio(), c.exemplo())).toList())).toList();
    }

    // ---------------------------------------------------------------- Templates para download
    public byte[] templateCsv(String tipo) {
        Template t = template(tipo);
        List<Object> exemplo = new ArrayList<>(t.campos().stream().map(c -> (Object) c.exemplo()).toList());
        return exportacao.csv(t.campos().stream().map(Campo::nome).toList(), List.of(exemplo));
    }

    public byte[] templateXlsx(String tipo) {
        Template t = template(tipo);
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet dados = wb.createSheet("dados");
            CellStyle obrig = estilo(wb, IndexedColors.DARK_GREEN);
            CellStyle opc = estilo(wb, IndexedColors.GREY_50_PERCENT);
            Row h = dados.createRow(0);
            Row ex = dados.createRow(1);
            for (int i = 0; i < t.campos().size(); i++) {
                Campo c = t.campos().get(i);
                Cell cell = h.createCell(i);
                cell.setCellValue(c.nome());
                cell.setCellStyle(c.obrigatorio() ? obrig : opc);
                ex.createCell(i).setCellValue(c.exemplo());
                dados.setColumnWidth(i, Math.max(14, c.nome().length() + 4) * 256);
            }
            Sheet inst = wb.createSheet("instrucoes");
            String[] cab = {"coluna", "obrigatória", "descrição", "exemplo"};
            Row ih = inst.createRow(0);
            for (int i = 0; i < cab.length; i++) {
                ih.createCell(i).setCellValue(cab[i]);
                ih.getCell(i).setCellStyle(obrig);
            }
            int r = 1;
            for (Campo c : t.campos()) {
                Row row = inst.createRow(r++);
                row.createCell(0).setCellValue(c.nome());
                row.createCell(1).setCellValue(c.obrigatorio() ? "SIM" : "NÃO");
                row.createCell(2).setCellValue(c.descricao());
                row.createCell(3).setCellValue(c.exemplo());
            }
            r++;
            inst.createRow(r++).createCell(0).setCellValue("Template: " + t.titulo() + " — identificador de negócio: " + String.join(" + ", t.chave()));
            inst.createRow(r++).createCell(0).setCellValue("A linha de exemplo (códigos iniciados por EXEMPLO) é ignorada automaticamente; substitua-a pelos dados reais.");
            inst.createRow(r++).createCell(0).setCellValue("Não informe IDs internos: relacionamentos são feitos pelos códigos (ex.: codigo_bairro, codigo_material, codigo_pev).");
            inst.createRow(r).createCell(0).setCellValue("Registros existentes não são excluídos quando ausentes da planilha.");
            inst.setColumnWidth(0, 26 * 256);
            inst.setColumnWidth(2, 90 * 256);
            inst.setColumnWidth(3, 30 * 256);
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao gerar template", e);
        }
    }

    private static CellStyle estilo(Workbook wb, IndexedColors cor) {
        CellStyle s = wb.createCellStyle();
        Font f = wb.createFont();
        f.setBold(true);
        f.setColor(IndexedColors.WHITE.getIndex());
        s.setFont(f);
        s.setFillForegroundColor(cor.getIndex());
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return s;
    }

    // ---------------------------------------------------------------- Análise
    public static String normalizar(String s) {
        return Textos.semAcento(s == null ? "" : s).toLowerCase(Locale.ROOT).trim().replaceAll("[^a-z0-9]+", "_").replaceAll("(^_|_$)", "");
    }

    /** Mapeamento automático: coluna do arquivo cujo nome normalizado coincide com o campo do template. */
    public static Map<String, String> mapearAutomatico(Template t, List<String> colunas) {
        Map<String, String> m = new LinkedHashMap<>();
        for (Campo c : t.campos()) {
            colunas.stream().filter(col -> normalizar(col).equals(c.nome())).findFirst().ifPresent(col -> m.put(c.nome(), col));
        }
        return m;
    }

    @Transactional
    public AnaliseImportacao analisar(String tipo, Importacao.Modo modo, String nomeArquivo, byte[] dados, Map<String, String> mapeamentoInformado, Long responsavelId) {
        Template t = template(tipo);
        if (dados == null || dados.length == 0) throw new NegocioException("ARQUIVO_VAZIO", "Arquivo vazio.");
        if (dados.length > 10 * 1024 * 1024) throw new NegocioException("ARQUIVO_GRANDE", "O arquivo excede 10 MB.");
        String hash = CriptografiaService.sha256(dados);
        if (importacoes.existsByTipoAndHashArquivoAndStatus(t.tipo(), hash, Importacao.Status.IMPORTADA)) {
            throw new ConflitoException("Este arquivo já foi importado anteriormente para \"" + t.titulo() + "\". O reprocessamento foi bloqueado.");
        }
        LeitorPlanilha.Planilha p = LeitorPlanilha.ler(nomeArquivo, dados);
        if (p.linhas().isEmpty()) throw new NegocioException("ARQUIVO_VAZIO", "A planilha não possui linhas de dados.");

        Map<String, String> mapeamento = new LinkedHashMap<>(mapearAutomatico(t, p.colunas()));
        if (mapeamentoInformado != null) mapeamentoInformado.forEach((campo, coluna) -> {
            if (t.campo(campo) == null) throw new NegocioException("Campo inexistente no template: " + campo);
            if (Textos.vazio(coluna)) mapeamento.remove(campo);
            else if (!p.colunas().contains(coluna)) throw new NegocioException("Coluna inexistente no arquivo: " + coluna);
            else mapeamento.put(campo, coluna);
        });
        List<String> faltando = t.campos().stream().filter(c -> c.obrigatorio() && !mapeamento.containsKey(c.nome())).map(Campo::nome).toList();

        Importacao imp = new Importacao();
        imp.setLote("IMP-" + LocalDate.now(PontuacaoService.FUSO).format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + Textos.codigoAleatorio(6));
        imp.setTipo(t.tipo());
        imp.setNomeArquivo(nomeArquivo == null ? "arquivo" : nomeArquivo.replaceAll("[^\\w.\\- ]", "_"));
        imp.setHashArquivo(hash);
        imp.setModo(modo);
        imp.setStatus(Importacao.Status.ANALISADA);
        imp.setResponsavel(usuarios.getReferenceById(responsavelId));
        try {
            imp.setMapeamento(JSON.writeValueAsString(mapeamento));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        imp.setTotalLinhas(p.linhas().size());
        importacoes.save(imp);

        // Referências existentes, carregadas uma vez por tabela
        Map<String, Set<String>> refs = new HashMap<>();
        for (Campo c : t.campos()) {
            if (c.tipo() == Campo.Tipo.REFERENCIA) refs.computeIfAbsent(c.tabelaReferencia(), tab ->
                    new HashSet<>(jdbc.getJdbcTemplate().queryForList("select codigo from " + tabelaSegura(tab), String.class)));
        }
        // Códigos que serão criados neste mesmo arquivo para auto-referência não são aceitos: importe a planilha pai antes.

        List<ItemImportacao> lista = new ArrayList<>();
        Map<String, List<ItemImportacao>> porChave = new HashMap<>();
        int linhaNum = 1;
        for (Map<String, String> bruta : p.linhas()) {
            linhaNum++;
            ItemImportacao item = new ItemImportacao();
            item.setImportacao(imp);
            item.setLinha(linhaNum);
            Map<String, String> valores = new LinkedHashMap<>();
            List<String> erros = new ArrayList<>();
            for (String f : faltando) erros.add("Coluna obrigatória não mapeada: " + f);
            for (Campo c : t.campos()) {
                String col = mapeamento.get(c.nome());
                String v = col == null ? "" : Objects.toString(bruta.get(col), "").trim();
                valores.put(c.nome(), v);
                validarCampo(c, v, refs, erros);
            }
            if (t.tipo().equals("VEICULOS") && !valores.get("placa").isEmpty()) valores.put("placa", valores.get("placa").toUpperCase(Locale.ROOT).replace("-", ""));
            String chave = t.chave().stream().map(valores::get).collect(Collectors.joining("|"));
            item.setChaveNegocio(chave.length() > 120 ? chave.substring(0, 120) : chave);
            item.setDados(json(valores));
            if (t.chave().stream().anyMatch(k -> valores.get(k).toUpperCase(Locale.ROOT).startsWith("EXEMPLO"))) {
                item.setAcao(ItemImportacao.Acao.IGNORAR);
                item.setErros(json(List.of("Linha de exemplo do template")));
            } else if (!erros.isEmpty()) {
                item.setAcao(ItemImportacao.Acao.INVALIDO);
                item.setErros(json(erros));
            } else {
                MapSqlParameterSource ps = parametros(t, valores);
                Long existe = jdbc.queryForObject(t.sqlExiste(), ps, Long.class);
                List<String> conflitos = conflitosAdicionais(t, valores);
                if (!conflitos.isEmpty()) {
                    item.setAcao(ItemImportacao.Acao.CONFLITO);
                    item.setErros(json(conflitos));
                } else if (existe != null && existe > 0) {
                    item.setAcao(modo == Importacao.Modo.UPSERT ? ItemImportacao.Acao.ATUALIZAR : ItemImportacao.Acao.IGNORAR);
                    if (modo == Importacao.Modo.SOMENTE_NOVOS) item.setErros(json(List.of("Registro já existe (modo: somente novos)")));
                } else {
                    item.setAcao(ItemImportacao.Acao.NOVO);
                }
                porChave.computeIfAbsent(chave, k -> new ArrayList<>()).add(item);
            }
            lista.add(item);
        }
        // Duplicidade dentro do arquivo: todas as ocorrências vão para revisão (conflito), nenhuma é gravada.
        porChave.values().stream().filter(l -> l.size() > 1).forEach(dups -> {
            String linhas = dups.stream().map(i -> String.valueOf(i.getLinha())).collect(Collectors.joining(", "));
            dups.forEach(i -> {
                i.setAcao(ItemImportacao.Acao.CONFLITO);
                i.setErros(json(List.of("Identificador duplicado no arquivo (linhas " + linhas + ")")));
            });
        });
        itens.saveAll(lista);
        contar(imp, lista);
        auditoria.registrar("ANALISAR_IMPORTACAO", "importacoes", imp.getId(), t.tipo() + " " + imp.getNomeArquivo() + " linhas=" + lista.size());
        return new AnaliseImportacao(ImportacaoDto.de(imp), p.colunas(), mapeamento, lista.stream().map(this::itemDto).toList());
    }

    private static String tabelaSegura(String tabela) {
        // Nomes de tabela vêm exclusivamente do catálogo de templates (nunca da requisição)
        if (!Set.of("bairros", "materiais", "pontos_entrega", "rotas", "equipes", "veiculos").contains(tabela)) throw new IllegalArgumentException(tabela);
        return tabela;
    }

    private List<String> conflitosAdicionais(Template t, Map<String, String> v) {
        List<String> c = new ArrayList<>();
        if (t.tipo().equals("VEICULOS")) {
            Long outro = jdbc.queryForObject("select count(*) from veiculos where placa = :placa and codigo <> :codigo",
                    new MapSqlParameterSource("placa", v.get("placa")).addValue("codigo", v.get("codigo_veiculo")), Long.class);
            if (outro != null && outro > 0) c.add("Placa já cadastrada para outro veículo");
        }
        return c;
    }

    public static void validarCampo(Campo c, String v, Map<String, Set<String>> refs, List<String> erros) {
        if (v.isEmpty()) {
            if (c.obrigatorio()) erros.add(c.nome() + ": obrigatório");
            return;
        }
        int errosAntes = erros.size();
        if (c.tamanhoMaximo() > 0 && v.length() > c.tamanhoMaximo()) erros.add(c.nome() + ": excede " + c.tamanhoMaximo() + " caracteres");
        try {
            switch (c.tipo()) {
                case INTEIRO -> Integer.parseInt(v);
                case DECIMAL -> new BigDecimal(v.replace(",", "."));
                case DATA -> data(v);
                case HORA -> LocalTime.parse(v.length() == 4 ? "0" + v : v.substring(0, Math.min(5, v.length())));
                case DIA_SEMANA -> {
                    if (diaSemana(v) == null) erros.add(c.nome() + ": use 1 a 7 ou SEG..DOM");
                }
                case ENUM -> {
                    if (!c.valores().contains(Textos.semAcento(v).toUpperCase(Locale.ROOT))) erros.add(c.nome() + ": valor inválido '" + v + "' (" + String.join(", ", c.valores()) + ")");
                }
                case REFERENCIA -> {
                    Set<String> existentes = refs.get(c.tabelaReferencia());
                    for (String cod : c.lista() ? v.split(";") : new String[]{v}) {
                        String k = cod.trim();
                        if (!k.isEmpty() && !existentes.contains(k)) erros.add(c.nome() + ": código '" + k + "' não encontrado em " + c.tabelaReferencia());
                    }
                }
                default -> { }
            }
        } catch (Exception e) {
            erros.add(c.nome() + ": formato inválido '" + v + "'");
        }
        if (c.nome().equals("latitude") && erros.size() == errosAntes) {
            double d = Double.parseDouble(v.replace(",", "."));
            if (d < -90 || d > 90) erros.add("latitude fora do intervalo");
        }
        if (c.nome().equals("longitude") && erros.size() == errosAntes) {
            double d = Double.parseDouble(v.replace(",", "."));
            if (d < -180 || d > 180) erros.add("longitude fora do intervalo");
        }
        if (c.nome().equals("raio_metros") && erros.size() == errosAntes) {
            int r = Integer.parseInt(v);
            if (r < 10 || r > 5000) erros.add("raio_metros deve estar entre 10 e 5000");
        }
        if (c.nome().equals("placa") && !v.toUpperCase(Locale.ROOT).replace("-", "").matches("^[A-Z]{3}\\d[A-Z0-9]\\d{2}$")) erros.add("placa inválida");
    }

    public static LocalDate data(String v) {
        if (v.matches("\\d{2}/\\d{2}/\\d{4}")) return LocalDate.parse(v, DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        return LocalDate.parse(v.length() > 10 ? v.substring(0, 10) : v);
    }

    public static Integer diaSemana(String v) {
        String n = Textos.semAcento(v).toUpperCase(Locale.ROOT).trim();
        if (n.matches("[1-7]")) return Integer.parseInt(n);
        return DIAS.get(n.length() >= 3 ? n.substring(0, 3) : n);
    }

    public static MapSqlParameterSource parametros(Template t, Map<String, String> valores) {
        MapSqlParameterSource ps = new MapSqlParameterSource();
        for (Campo c : t.campos()) {
            String v = valores.getOrDefault(c.nome(), "");
            Object o;
            int sqlType;
            switch (c.tipo()) {
                case INTEIRO -> { o = v.isEmpty() ? null : Integer.parseInt(v); sqlType = java.sql.Types.INTEGER; }
                case DECIMAL -> { o = v.isEmpty() ? null : new BigDecimal(v.replace(",", ".")); sqlType = java.sql.Types.NUMERIC; }
                case DATA -> { o = v.isEmpty() ? null : Date.valueOf(data(v)); sqlType = java.sql.Types.DATE; }
                case HORA -> { o = v.isEmpty() ? null : Time.valueOf(LocalTime.parse(v.length() == 4 ? "0" + v : v.substring(0, 5))); sqlType = java.sql.Types.TIME; }
                case DIA_SEMANA -> { o = v.isEmpty() ? null : diaSemana(v); sqlType = java.sql.Types.SMALLINT; }
                case ENUM -> {
                    String n = Textos.semAcento(v).toUpperCase(Locale.ROOT);
                    if (c.valores().equals(List.of("SIM", "NAO"))) { o = v.isEmpty() ? null : n.equals("SIM"); sqlType = java.sql.Types.BOOLEAN; }
                    else { o = v.isEmpty() ? null : n; sqlType = java.sql.Types.VARCHAR; }
                }
                default -> { o = v.isEmpty() ? null : v; sqlType = java.sql.Types.VARCHAR; }
            }
            ps.addValue(c.nome(), o, sqlType);
        }
        return ps;
    }

    private void contar(Importacao imp, List<ItemImportacao> lista) {
        imp.setRejeitados((int) lista.stream().filter(i -> i.getAcao() == ItemImportacao.Acao.INVALIDO).count());
        imp.setConflitos((int) lista.stream().filter(i -> i.getAcao() == ItemImportacao.Acao.CONFLITO).count());
        imp.setIgnorados((int) lista.stream().filter(i -> i.getAcao() == ItemImportacao.Acao.IGNORAR).count());
        imp.setInseridos((int) lista.stream().filter(i -> i.getAcao() == ItemImportacao.Acao.NOVO).count());
        imp.setAtualizados((int) lista.stream().filter(i -> i.getAcao() == ItemImportacao.Acao.ATUALIZAR).count());
    }

    // ---------------------------------------------------------------- Confirmação
    @Transactional
    public ImportacaoDto confirmar(Long id) {
        Importacao imp = importacoes.findById(id).orElseThrow(() -> new NaoEncontradoException("Importação não encontrada"));
        if (imp.getStatus() != Importacao.Status.ANALISADA) throw new ConflitoException("Esta importação já foi processada (" + imp.getStatus() + ").");
        if (importacoes.existsByTipoAndHashArquivoAndStatus(imp.getTipo(), imp.getHashArquivo(), Importacao.Status.IMPORTADA)) {
            throw new ConflitoException("Este arquivo já foi importado anteriormente. O reprocessamento foi bloqueado.");
        }
        Template t = template(imp.getTipo());
        String sql = t.sqlUpsert().replace("{CONFLITO}", imp.getModo() == Importacao.Modo.UPSERT ? t.acaoUpdate() : "do nothing") + " returning (xmax = 0) as inserido";
        int ins = 0, upd = 0, ign = 0;
        for (ItemImportacao item : itens.findByImportacaoIdOrderByLinha(id)) {
            if (item.getAcao() != ItemImportacao.Acao.NOVO && item.getAcao() != ItemImportacao.Acao.ATUALIZAR) continue;
            Map<String, String> valores = mapa(item.getDados());
            MapSqlParameterSource ps = parametros(t, valores);
            List<Boolean> r = jdbc.query(sql, ps, (rs, i) -> rs.getBoolean(1));
            if (r.isEmpty()) {
                ign++;
                item.setResultado("IGNORADO");
            } else if (r.get(0)) {
                ins++;
                item.setResultado("INSERIDO");
            } else {
                upd++;
                item.setResultado("ATUALIZADO");
            }
            t.sqlAposGravar().forEach((campo, sqlLista) -> {
                String v = valores.getOrDefault(campo, "");
                for (String cod : v.split(";")) {
                    if (cod.isBlank()) continue;
                    jdbc.update(sqlLista, parametros(t, valores).addValue("item", cod.trim()));
                }
            });
        }
        imp.setInseridos(ins);
        imp.setAtualizados(upd);
        imp.setIgnorados(imp.getIgnorados() + ign);
        imp.setStatus(Importacao.Status.IMPORTADA);
        imp.setConcluidoEm(Instant.now());
        imp.setMensagem("Importação concluída: " + ins + " inseridos, " + upd + " atualizados, " + imp.getIgnorados() + " ignorados, "
                + imp.getRejeitados() + " inválidos, " + imp.getConflitos() + " em conflito (revisão).");
        try {
            importacoes.saveAndFlush(imp);
        } catch (DataIntegrityViolationException e) {
            throw new ConflitoException("Este arquivo já foi importado anteriormente. O reprocessamento foi bloqueado.");
        }
        auditoria.registrar("CONFIRMAR_IMPORTACAO", "importacoes", imp.getId(), imp.getMensagem());
        return ImportacaoDto.de(imp);
    }

    @Transactional
    public ImportacaoDto cancelar(Long id) {
        Importacao imp = importacoes.findById(id).orElseThrow(() -> new NaoEncontradoException("Importação não encontrada"));
        if (imp.getStatus() != Importacao.Status.ANALISADA) throw new ConflitoException("Somente análises pendentes podem ser canceladas.");
        imp.setStatus(Importacao.Status.CANCELADA);
        imp.setConcluidoEm(Instant.now());
        auditoria.registrar("CANCELAR_IMPORTACAO", "importacoes", id, null);
        return ImportacaoDto.de(imp);
    }

    @Transactional(readOnly = true)
    public Pagina<ImportacaoDto> historico(int pagina, int tamanho) {
        return Pagina.de(importacoes.findAllByOrderByCriadoEmDesc(PageRequest.of(pagina, Math.min(tamanho, 100))), ImportacaoDto::de);
    }

    @Transactional(readOnly = true)
    public AnaliseImportacao detalhe(Long id) {
        Importacao imp = importacoes.findById(id).orElseThrow(() -> new NaoEncontradoException("Importação não encontrada"));
        Map<String, String> mapeamento = mapa(imp.getMapeamento());
        return new AnaliseImportacao(ImportacaoDto.de(imp), new ArrayList<>(mapeamento.values()), mapeamento,
                itens.findByImportacaoIdOrderByLinha(id).stream().map(this::itemDto).toList());
    }

    @Transactional(readOnly = true)
    public byte[] relatorioErros(Long id) {
        importacoes.findById(id).orElseThrow(() -> new NaoEncontradoException("Importação não encontrada"));
        List<List<Object>> linhas = itens.findByImportacaoIdOrderByLinha(id).stream()
                .filter(i -> i.getAcao() == ItemImportacao.Acao.INVALIDO || i.getAcao() == ItemImportacao.Acao.CONFLITO || i.getAcao() == ItemImportacao.Acao.IGNORAR)
                .map(i -> List.<Object>of(i.getLinha(), Objects.toString(i.getChaveNegocio(), ""), i.getAcao().name(), String.join(" | ", lista(i.getErros()))))
                .toList();
        return exportacao.csv(List.of("linha", "identificador", "situacao", "erros"), linhas);
    }

    private ItemImportacaoDto itemDto(ItemImportacao i) {
        return new ItemImportacaoDto(i.getId(), i.getLinha(), i.getChaveNegocio(), mapa(i.getDados()), i.getAcao().name(), lista(i.getErros()), i.getResultado());
    }

    private static String json(Object o) {
        try {
            return JSON.writeValueAsString(o);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static Map<String, String> mapa(String json) {
        try {
            return json == null ? Map.of() : JSON.readValue(json, new TypeReference<LinkedHashMap<String, String>>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    private static List<String> lista(String json) {
        try {
            return json == null ? List.of() : JSON.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
