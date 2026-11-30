package br.vassouras.sustentavel.config;

import br.vassouras.sustentavel.comum.CriptografiaService;
import br.vassouras.sustentavel.dominio.*;
import br.vassouras.sustentavel.repositorio.*;
import br.vassouras.sustentavel.servico.PontuacaoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Carrega DADOS FICTÍCIOS DE DEMONSTRAÇÃO quando app.demo.habilitado=true e o banco não possui funcionários.
 * Todos os registros criados aqui são identificados (dado_demonstracao = true, prefixo "[DEMONSTRAÇÃO]" ou origem DEMONSTRACAO).
 * Bairros, pontos, rotas, horários, parceiros e recompensas NÃO são informações oficiais da Prefeitura.
 */
@Component
@ConditionalOnProperty(prefix = "app.demo", name = "habilitado", havingValue = "true")
public class DadosDemonstracao implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DadosDemonstracao.class);
    public static final String SENHA_DEMO = "Vassouras@2026";

    private final UsuarioRepository usuarios;
    private final FuncionarioRepository funcionarios;
    private final PerfilRepository perfis;
    private final BairroRepository bairros;
    private final MaterialRepository materiais;
    private final PontoEntregaRepository pontos;
    private final RotaRepository rotas;
    private final ProgramacaoColetaRepository programacoes;
    private final VeiculoRepository veiculos;
    private final EquipeRepository equipes;
    private final ComunicadoColetaRepository comunicados;
    private final RegraPontuacaoRepository regras;
    private final ParceiroRepository parceiros;
    private final RecompensaRepository recompensas;
    private final NoticiaRepository noticias;
    private final CampanhaRepository campanhas;
    private final EntregaRepository entregas;
    private final ValidacaoEntregaRepository validacoes;
    private final RegistroColetaRepository registros;
    private final PontuacaoService pontuacao;
    private final PasswordEncoder encoder;
    private final CriptografiaService cripto;

    public DadosDemonstracao(UsuarioRepository usuarios, FuncionarioRepository funcionarios, PerfilRepository perfis, BairroRepository bairros,
                             MaterialRepository materiais, PontoEntregaRepository pontos, RotaRepository rotas, ProgramacaoColetaRepository programacoes,
                             VeiculoRepository veiculos, EquipeRepository equipes, ComunicadoColetaRepository comunicados, RegraPontuacaoRepository regras,
                             ParceiroRepository parceiros, RecompensaRepository recompensas, NoticiaRepository noticias, CampanhaRepository campanhas,
                             EntregaRepository entregas, ValidacaoEntregaRepository validacoes, RegistroColetaRepository registros,
                             PontuacaoService pontuacao, PasswordEncoder encoder, CriptografiaService cripto) {
        this.usuarios = usuarios;
        this.funcionarios = funcionarios;
        this.perfis = perfis;
        this.bairros = bairros;
        this.materiais = materiais;
        this.pontos = pontos;
        this.rotas = rotas;
        this.programacoes = programacoes;
        this.veiculos = veiculos;
        this.equipes = equipes;
        this.comunicados = comunicados;
        this.regras = regras;
        this.parceiros = parceiros;
        this.recompensas = recompensas;
        this.noticias = noticias;
        this.campanhas = campanhas;
        this.entregas = entregas;
        this.validacoes = validacoes;
        this.registros = registros;
        this.pontuacao = pontuacao;
        this.encoder = encoder;
        this.cripto = cripto;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (funcionarios.count() > 0) return;
        log.warn("Carregando DADOS FICTÍCIOS DE DEMONSTRAÇÃO (app.demo.habilitado=true). Não utilize em produção.");
        String senha = encoder.encode(SENHA_DEMO);

        Usuario admin = funcionario("Administrador Demonstração", "admin@demo.vassouras-sustentavel.local", "TI / Administração", "Administrador do sistema", senha, Perfil.ADMIN, null);
        funcionario("Gestora Ambiental Demonstração", "gestor@demo.vassouras-sustentavel.local", "Meio Ambiente", "Gestora ambiental", senha, Perfil.GESTOR_AMBIENTAL, admin);
        funcionario("Operador de Coleta Demonstração", "operador@demo.vassouras-sustentavel.local", "Serviços Públicos", "Encarregado de coleta", senha, Perfil.OPERADOR_COLETA, admin);
        Usuario fiscal = funcionario("Fiscal Demonstração", "fiscal@demo.vassouras-sustentavel.local", "Meio Ambiente", "Fiscal ambiental", senha, Perfil.FISCAL, admin);
        funcionario("Comunicação Demonstração", "campanhas@demo.vassouras-sustentavel.local", "Comunicação", "Gestor de campanhas", senha, Perfil.GESTOR_CAMPANHAS, admin);

        // Bairros: nomes usados apenas para demonstração; a lista oficial deve ser importada pela Prefeitura (template BAIRROS).
        Bairro centro = bairro("DEMO-CENTRO", "Centro", "URBANA", -22.4036, -43.6627);
        Bairro residencia = bairro("DEMO-RESIDENCIA", "Residência", "URBANA", -22.4085, -43.6585);
        Bairro madruga = bairro("DEMO-MADRUGA", "Madruga", "URBANA", -22.3985, -43.6700);
        Bairro grecco = bairro("DEMO-GRECCO", "Grecco", "URBANA", -22.4120, -43.6660);
        Bairro andrade = bairro("DEMO-ANDRADE-PINTO", "Andrade Pinto", "RURAL", -22.3600, -43.6170);
        Bairro ferreiros = bairro("DEMO-SAO-SEBASTIAO-FERREIROS", "São Sebastião dos Ferreiros", "RURAL", -22.4570, -43.6800);

        Map<String, Material> m = new HashMap<>();
        materiais.findAll().forEach(x -> m.put(x.getCodigo(), x));

        PontoEntrega p1 = ponto("DEMO-PEV-001", "[DEMONSTRAÇÃO] PEV Praça Barão de Campo Belo", PontoEntrega.Tipo.PEV, "Praça Barão de Campo Belo (localização ilustrativa)", centro,
                -22.40362, -43.66268, 80, "Todos os dias, 7h às 19h", PontoEntrega.ModoValidacao.FUNCIONARIO, m, "PAPEL", "PLASTICO", "METAL", "VIDRO");
        PontoEntrega p2 = ponto("DEMO-ECO-002", "[DEMONSTRAÇÃO] Ecoponto Estação Ferroviária", PontoEntrega.Tipo.ECOPONTO, "Entorno da antiga estação ferroviária (localização ilustrativa)", centro,
                -22.40560, -43.66050, 120, "Seg a sáb, 8h às 17h", PontoEntrega.ModoValidacao.PESAGEM, m, "PAPEL", "PLASTICO", "METAL", "VIDRO", "ELETRONICOS", "OLEO");
        PontoEntrega p3 = ponto("DEMO-PEV-003", "[DEMONSTRAÇÃO] Ponto de Óleo e Pilhas - Residência", PontoEntrega.Tipo.PARCEIRO, "Rua fictícia da Residência, 100", residencia,
                -22.40850, -43.65850, 60, "Seg a sex, 9h às 18h", PontoEntrega.ModoValidacao.FUNCIONARIO, m, "OLEO", "PILHAS", "LAMPADAS");
        PontoEntrega p4 = ponto("DEMO-COOP-004", "[DEMONSTRAÇÃO] Cooperativa de Recicladores", PontoEntrega.Tipo.COOPERATIVA, "Estrada fictícia do Madruga, km 2", madruga,
                -22.39850, -43.67000, 150, "Seg a sex, 8h às 16h", PontoEntrega.ModoValidacao.PESAGEM, m, "PAPEL", "PLASTICO", "METAL", "VIDRO");
        PontoEntrega p5 = ponto("DEMO-PEV-005", "[DEMONSTRAÇÃO] PEV Compostagem Comunitária", PontoEntrega.Tipo.PEV, "Horta comunitária fictícia do Grecco", grecco,
                -22.41200, -43.66600, 80, "Ter e qui, 7h às 11h", PontoEntrega.ModoValidacao.FUNCIONARIO, m, "ORGANICO");
        PontoEntrega p6 = ponto("DEMO-PEV-006", "[DEMONSTRAÇÃO] PEV Andrade Pinto", PontoEntrega.Tipo.PREDIO_PUBLICO, "Prédio público fictício de Andrade Pinto", andrade,
                -22.36000, -43.61700, 100, "Seg a sex, 8h às 17h", PontoEntrega.ModoValidacao.FUNCIONARIO, m, "PAPEL", "PLASTICO", "PILHAS");
        p6.setStatus(PontoEntrega.Status.MANUTENCAO);

        Veiculo v = new Veiculo();
        v.setCodigo("DEMO-VEI-01"); v.setPlaca("DEM0A01"); v.setModelo("Caminhão baú (demonstração)"); v.setTipo("Coleta seletiva"); v.setCapacidadeKg(new BigDecimal("4000"));
        veiculos.save(v);
        Equipe eq = new Equipe();
        eq.setCodigo("DEMO-EQ-01"); eq.setNome("Equipe de demonstração"); eq.setQuantidadeMembros(4);
        equipes.save(eq);

        Rota r1 = rota("DEMO-ROTA-01", "[DEMONSTRAÇÃO] Rota Centro e Residência", Rota.TipoColeta.SELETIVA, centro, residencia);
        Rota r2 = rota("DEMO-ROTA-02", "[DEMONSTRAÇÃO] Rota Madruga e Grecco", Rota.TipoColeta.SELETIVA, madruga, grecco);
        Rota r3 = rota("DEMO-ROTA-03", "[DEMONSTRAÇÃO] Rota Distritos", Rota.TipoColeta.SELETIVA, andrade, ferreiros);
        programacao("DEMO-PROG-01", r1, 1, "08:00", "12:00", v, eq, m, "PAPEL", "PLASTICO", "METAL", "VIDRO");
        programacao("DEMO-PROG-02", r1, 4, "08:00", "12:00", v, eq, m, "PAPEL", "PLASTICO", "METAL", "VIDRO");
        programacao("DEMO-PROG-03", r2, 2, "13:00", "17:00", v, eq, m, "PAPEL", "PLASTICO", "METAL");
        programacao("DEMO-PROG-04", r3, 5, null, null, v, eq, m, "PAPEL", "PLASTICO");

        ComunicadoColeta c = new ComunicadoColeta();
        c.setTitulo("[DEMONSTRAÇÃO] Exemplo de comunicado de alteração na coleta");
        c.setMensagem("Este é um comunicado fictício para demonstrar como a Prefeitura informa alterações na programação (feriados, chuvas, manutenção de veículos).");
        c.setRota(r2);
        c.setDataInicio(LocalDate.now(PontuacaoService.FUSO).minusDays(1));
        c.setDataFim(LocalDate.now(PontuacaoService.FUSO).plusDays(30));
        c.setCriadoPor(admin);
        comunicados.save(c);

        // Regras de pontuação de demonstração (valores ilustrativos; devem ser definidos pela Prefeitura)
        regra("DEMO-R-PAPEL", "Papel e papelão (demonstração)", m.get("PAPEL"), "5", 500, 30, 365);
        regra("DEMO-R-PLASTICO", "Plástico (demonstração)", m.get("PLASTICO"), "8", 500, 30, 365);
        regra("DEMO-R-VIDRO", "Vidro (demonstração)", m.get("VIDRO"), "4", 400, 30, 365);
        regra("DEMO-R-METAL", "Metal (demonstração)", m.get("METAL"), "10", 500, 30, 365);
        regra("DEMO-R-OLEO", "Óleo de cozinha (demonstração)", m.get("OLEO"), "15", 300, 30, 365);
        regra("DEMO-R-PILHAS", "Pilhas e baterias (demonstração)", m.get("PILHAS"), "3", 150, 30, 365);
        regra("DEMO-R-LAMPADAS", "Lâmpadas (demonstração)", m.get("LAMPADAS"), "5", 150, 30, 365);
        regra("DEMO-R-ELETRONICOS", "Eletroeletrônicos (demonstração)", m.get("ELETRONICOS"), "20", 400, 30, 365);
        regra("DEMO-R-ORGANICO", "Orgânicos para compostagem (demonstração)", m.get("ORGANICO"), "2", 200, 30, 365);
        RegraPontuacao outra = new RegraPontuacao();
        outra.setCodigo("DEMO-R-OFICINA"); outra.setNome("Participação em oficina de educação ambiental (demonstração)");
        outra.setTipoAtividade(RegraPontuacao.TipoAtividade.OUTRA); outra.setPontosPorUnidade(new BigDecimal("30")); outra.setValidadeDias(365);
        regras.save(outra);

        Parceiro parc = new Parceiro();
        parc.setNome("[DEMONSTRAÇÃO] Comércio Parceiro Fictício"); parc.setContato("Contato fictício"); parc.setDadoDemonstracao(true);
        parceiros.save(parc);
        recompensa("[DEMONSTRAÇÃO] Selo Cidadão Sustentável", "Selo digital exibido no perfil do participante.", Recompensa.Tipo.SELO, 100, null, 1, null);
        recompensa("[DEMONSTRAÇÃO] Certificado de participação ambiental", "Certificado em PDF emitido pela Prefeitura após aprovação.", Recompensa.Tipo.CERTIFICADO, 300, null, 1, null);
        recompensa("[DEMONSTRAÇÃO] Ecobag reutilizável", "Brinde retirado em local informado na aprovação.", Recompensa.Tipo.BRINDE, 500, 50, 2, null);
        recompensa("[DEMONSTRAÇÃO] Desconto em comércio parceiro", "Cupom de desconto em estabelecimento parceiro fictício.", Recompensa.Tipo.DESCONTO_PARCEIRO, 800, 20, 1, parc);
        recompensa("[DEMONSTRAÇÃO] Benefício municipal (depende de lei)", "Exemplo de benefício que só pode ser liberado após regulamentação municipal. Permanece indisponível.", Recompensa.Tipo.BENEFICIO_MUNICIPAL, 2000, null, 1, null);

        noticia("Como separar os recicláveis em casa", Noticia.Categoria.EDUCACAO, "/images/praca-barao.jpg", true,
                "Separe em pelo menos três grupos: recicláveis secos, orgânicos e rejeitos. Pequenas atitudes facilitam o trabalho de quem coleta.",
                "Separar corretamente é o primeiro passo para que o material reciclável chegue limpo às cooperativas e indústrias.\n\n" +
                "1. Recicláveis secos: papel, plástico, metal e vidro. Lave rapidamente as embalagens e deixe secar.\n" +
                "2. Orgânicos: restos de alimentos, cascas e borra de café. Podem virar adubo por meio de compostagem.\n" +
                "3. Rejeitos: papel higiênico, fraldas, guardanapos usados e materiais contaminados.\n\n" +
                "Resíduos especiais, como pilhas, lâmpadas, eletrônicos e óleo de cozinha, nunca devem ir para o lixo comum. Use a busca \"Onde descartar?\" para encontrar pontos que os recebem.");
        noticia("Óleo de cozinha usado: por que não jogar na pia", Noticia.Categoria.EDUCACAO, "/images/paisagem-rural.jpg", true,
                "O óleo descartado na pia entope a rede de esgoto e contamina rios e nascentes. Guarde em garrafa PET e entregue em um ponto de coleta.",
                "Depois de esfriar, coe o óleo e guarde em uma garrafa PET bem fechada. Quando a garrafa estiver cheia, leve até um ponto que receba óleo.\n\n" +
                "O óleo coletado pode ser transformado em sabão, biodiesel e outros produtos. Assim, o resíduo deixa de poluir e volta à cadeia produtiva.");
        noticia("[DEMONSTRAÇÃO] Plataforma Vassouras Sustentável em fase de testes", Noticia.Categoria.NOTICIA, "/images/igreja-matriz.jpg", true,
                "Este conteúdo é fictício e serve para demonstrar a área de notícias administrada pela Prefeitura.",
                "Esta notícia é um exemplo de demonstração. Na versão oficial, a equipe de comunicação publica aqui as notícias, campanhas e iniciativas ambientais do município.");
        noticia("Lixo eletrônico: apague seus dados antes de descartar", Noticia.Categoria.EDUCACAO, "/images/estacao-ferroviaria.jpg", false,
                "Celulares e computadores guardam informações pessoais. Faça backup, restaure as configurações de fábrica e retire chips e cartões de memória.",
                "Antes de entregar um equipamento eletrônico: faça backup dos arquivos, saia das suas contas, restaure as configurações de fábrica e retire chip e cartão de memória. Não desmonte o aparelho: componentes como baterias podem oferecer riscos.");

        Campanha camp = new Campanha();
        camp.setTitulo("[DEMONSTRAÇÃO] Mutirão de coleta de eletrônicos");
        camp.setSlug("demonstracao-mutirao-eletronicos");
        camp.setResumo("Campanha fictícia para demonstrar inscrições e pontuação por participação.");
        camp.setDescricao("Exemplo de campanha cadastrada pela Prefeitura. O cidadão se inscreve pela plataforma e, após a confirmação de presença por um funcionário, recebe os pontos definidos na campanha.");
        camp.setImagemUrl("/images/casa-da-hera.jpg");
        camp.setDataInicio(LocalDate.now(PontuacaoService.FUSO).minusDays(5));
        camp.setDataFim(LocalDate.now(PontuacaoService.FUSO).plusDays(60));
        camp.setPontosParticipacao(50);
        camp.setVagas(200);
        camp.setDestaqueHome(true);
        camp.setStatus(Campanha.Status.PUBLICADA);
        camp.setDadoDemonstracao(true);
        camp.setCriadoPor(admin);
        campanhas.save(camp);

        // Cidadãos fictícios (CPFs de teste matematicamente válidos, sem correspondência com pessoas reais conhecidas)
        Usuario maria = cidadao("Maria Demonstração", "maria@demo.vassouras-sustentavel.local", "52998224725", centro, senha);
        cidadao("João Demonstração", "joao@demo.vassouras-sustentavel.local", "11144477735", residencia, senha);

        // Entrega aprovada com pontos e outra pendente para Maria
        Entrega e1 = entrega(maria, p1, "DEMO-ENT-0001", Entrega.Status.APROVADA, m.get("PAPEL"), "4.5", "4.000", 20);
        validacao(e1, fiscal, "APROVADA", "Material conferido no ponto (demonstração).");
        pontuacao.creditar(maria.getId(), 20, MovimentacaoPontos.Origem.ENTREGA, e1.getId(), regras.findByCodigo("DEMO-R-PAPEL").orElse(null), m.get("PAPEL"),
                "Entrega DEMO-ENT-0001 - Papel e papelão (demonstração)", fiscal);
        entrega(maria, p3, "DEMO-ENT-0002", Entrega.Status.PENDENTE, m.get("OLEO"), "2", null, 0);

        // Registros históricos de pesagem (fictícios) para os gráficos do painel
        Random rnd = new Random(42);
        LocalDate hoje = LocalDate.now(PontuacaoService.FUSO);
        String[] cods = {"PAPEL", "PLASTICO", "VIDRO", "METAL"};
        for (int mes = 5; mes >= 0; mes--) {
            for (String cod : cods) {
                RegistroColeta rc = new RegistroColeta();
                rc.setCodigo("DEMO-RC-" + mes + "-" + cod);
                rc.setDataColeta(hoje.minusMonths(mes).withDayOfMonth(10));
                rc.setRota(mes % 2 == 0 ? r1 : r2);
                rc.setBairro(mes % 2 == 0 ? centro : madruga);
                rc.setMaterial(m.get(cod));
                rc.setQuantidade(BigDecimal.valueOf(150 + rnd.nextInt(450)));
                rc.setTipoQuantidade("PESADA");
                rc.setOrigem("DEMONSTRACAO");
                rc.setObservacao("Registro fictício de demonstração");
                registros.save(rc);
            }
        }
        log.warn("Dados de demonstração criados. Senha de todos os usuários fictícios: definida em DadosDemonstracao.SENHA_DEMO (ver README).");
    }

    private Usuario funcionario(String nome, String email, String setor, String cargo, String senhaHash, String perfil, Usuario criadoPor) {
        Usuario u = new Usuario();
        u.setTipo(Usuario.Tipo.FUNCIONARIO);
        u.setNome(nome);
        u.setEmail(email);
        u.setSenhaHash(senhaHash);
        u.setEmailConfirmado(true);
        u.getPerfis().add(perfis.findByCodigo(perfil).orElseThrow());
        usuarios.save(u);
        Funcionario f = new Funcionario();
        f.setUsuario(u);
        f.setSetor(setor);
        f.setCargo(cargo);
        f.setCriadoPor(criadoPor);
        funcionarios.save(f);
        return u;
    }

    private Usuario cidadao(String nome, String email, String cpf, Bairro bairro, String senhaHash) {
        Usuario u = new Usuario();
        u.setTipo(Usuario.Tipo.CIDADAO);
        u.setNome(nome);
        u.setEmail(email);
        u.setSenhaHash(senhaHash);
        u.setCpfHash(cripto.hmac(cpf));
        u.setCpfCifrado(cripto.cifrar(cpf));
        u.setCpfFinal(cpf.substring(9));
        u.setTelefone("24999990000");
        u.setBairro(bairro);
        u.setEmailConfirmado(true);
        u.setConsentimentoEm(Instant.now());
        u.getPerfis().add(perfis.findByCodigo(Perfil.CIDADAO).orElseThrow());
        return usuarios.save(u);
    }

    private Bairro bairro(String codigo, String nome, String zona, double lat, double lon) {
        Bairro b = new Bairro();
        b.setCodigo(codigo);
        b.setNome(nome);
        b.setZona(zona);
        b.setRegiao("Demonstração");
        b.setLatitude(BigDecimal.valueOf(lat));
        b.setLongitude(BigDecimal.valueOf(lon));
        b.setDadoDemonstracao(true);
        return bairros.save(b);
    }

    private PontoEntrega ponto(String codigo, String nome, PontoEntrega.Tipo tipo, String endereco, Bairro bairro, double lat, double lon, int raio,
                               String horario, PontoEntrega.ModoValidacao modo, Map<String, Material> m, String... mats) {
        PontoEntrega p = new PontoEntrega();
        p.setCodigo(codigo);
        p.setNome(nome);
        p.setTipo(tipo);
        p.setDescricao("Ponto fictício criado para demonstração da plataforma. Não corresponde a um local oficial de coleta.");
        p.setEndereco(endereco);
        p.setBairro(bairro);
        p.setLatitude(BigDecimal.valueOf(lat));
        p.setLongitude(BigDecimal.valueOf(lon));
        p.setRaioMetros(raio);
        p.setHorarioFuncionamento(horario);
        p.setModoValidacao(modo);
        p.setResponsavel("Secretaria responsável (demonstração)");
        p.setQrToken(CriptografiaService.tokenAleatorio());
        p.setDadoDemonstracao(true);
        for (String c : mats) p.getMateriais().add(m.get(c));
        return pontos.save(p);
    }

    private Rota rota(String codigo, String nome, Rota.TipoColeta tipo, Bairro... bs) {
        Rota r = new Rota();
        r.setCodigo(codigo);
        r.setNome(nome);
        r.setTipoColeta(tipo);
        r.setDescricao("Rota fictícia de demonstração.");
        r.setDadoDemonstracao(true);
        r.getBairros().addAll(Arrays.asList(bs));
        return rotas.save(r);
    }

    private void programacao(String codigo, Rota r, int dia, String ini, String fim, Veiculo v, Equipe e, Map<String, Material> m, String... mats) {
        ProgramacaoColeta p = new ProgramacaoColeta();
        p.setCodigo(codigo);
        p.setRota(r);
        p.setDiaSemana((short) dia);
        p.setHoraInicio(ini == null ? null : LocalTime.parse(ini));
        p.setHoraFim(fim == null ? null : LocalTime.parse(fim));
        p.setVeiculo(v);
        p.setEquipe(e);
        p.setObservacao("[DEMONSTRAÇÃO] Horário fictício - consulte a Prefeitura para a programação oficial.");
        for (String c : mats) p.getMateriais().add(m.get(c));
        programacoes.save(p);
    }

    private void regra(String codigo, String nome, Material mat, String pts, int limite, int periodo, int validade) {
        RegraPontuacao r = new RegraPontuacao();
        r.setCodigo(codigo);
        r.setNome(nome);
        r.setTipoAtividade(RegraPontuacao.TipoAtividade.ENTREGA_MATERIAL);
        r.setMaterial(mat);
        r.setPontosPorUnidade(new BigDecimal(pts));
        r.setLimitePontosPeriodo(limite);
        r.setPeriodoLimiteDias(periodo);
        r.setValidadeDias(validade);
        regras.save(r);
    }

    private void recompensa(String nome, String desc, Recompensa.Tipo tipo, int custo, Integer estoque, Integer limite, Parceiro parceiro) {
        Recompensa r = new Recompensa();
        r.setNome(nome);
        r.setDescricao(desc);
        r.setTipo(tipo);
        r.setCustoPontos(custo);
        r.setEstoque(estoque);
        r.setLimitePorUsuario(limite);
        r.setParceiro(parceiro);
        r.setRequerRegulamentacao(tipo == Recompensa.Tipo.BENEFICIO_MUNICIPAL);
        r.setDadoDemonstracao(true);
        recompensas.save(r);
    }

    private void noticia(String titulo, Noticia.Categoria cat, String imagem, boolean destaque, String resumo, String conteudo) {
        Noticia n = new Noticia();
        n.setTitulo(titulo);
        n.setSlug(br.vassouras.sustentavel.comum.Textos.slug(titulo));
        n.setCategoria(cat);
        n.setImagemUrl(imagem);
        n.setDestaqueHome(destaque);
        n.setResumo(resumo);
        n.setConteudo(conteudo);
        n.setStatus(Noticia.Status.PUBLICADA);
        n.setPublicadoEm(Instant.now().minus(noticias.count(), ChronoUnit.DAYS));
        n.setDadoDemonstracao(true);
        noticias.save(n);
    }

    private Entrega entrega(Usuario u, PontoEntrega p, String codigo, Entrega.Status status, Material mat, String declarada, String validada, int pts) {
        Entrega e = new Entrega();
        e.setCodigo(codigo);
        e.setChaveIdempotencia("demo-" + codigo.toLowerCase(Locale.ROOT));
        e.setUsuario(u);
        e.setPonto(p);
        e.setLatitude(p.getLatitude().add(new BigDecimal("0.0001")));
        e.setLongitude(p.getLongitude());
        e.setPrecisaoMetros(new BigDecimal("12"));
        e.setDistanciaMetros(new BigDecimal("11.1"));
        e.setStatus(status);
        e.setPontosCreditados(pts);
        EntregaItem i = new EntregaItem();
        i.setMaterial(mat);
        i.setQuantidadeDeclarada(new BigDecimal(declarada));
        i.setQuantidadeValidada(validada == null ? null : new BigDecimal(validada));
        i.setPontos(pts);
        e.adicionarItem(i);
        return entregas.saveAndFlush(e);
    }

    private void validacao(Entrega e, Usuario validador, String decisao, String just) {
        ValidacaoEntrega v = new ValidacaoEntrega();
        v.setEntrega(e);
        v.setValidador(validador);
        v.setDecisao(decisao);
        v.setJustificativa(just);
        validacoes.save(v);
    }
}
