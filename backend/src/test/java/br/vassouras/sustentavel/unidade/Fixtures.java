package br.vassouras.sustentavel.unidade;

import br.vassouras.sustentavel.config.AppProperties;
import br.vassouras.sustentavel.dominio.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Base64;

/** Objetos de apoio para testes unitários. */
public final class Fixtures {
    private Fixtures() {}

    public static AppProperties props() {
        AppProperties p = new AppProperties();
        p.getJwt().setSegredo("segredo-de-teste-com-mais-de-32-caracteres-123456");
        p.getCripto().setChaveCpf(Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes()));
        p.getCripto().setChaveHash("chave-hash-de-teste-com-mais-de-32-caracteres");
        return p;
    }

    public static Usuario cidadao(long id) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setTipo(Usuario.Tipo.CIDADAO);
        u.setNome("Cidadão " + id);
        u.setEmail("cidadao" + id + "@teste.local");
        u.setEmailConfirmado(true);
        u.setStatus(Usuario.Status.ATIVO);
        Perfil p = new Perfil();
        p.setCodigo(Perfil.CIDADAO);
        u.getPerfis().add(p);
        return u;
    }

    public static Usuario funcionario(long id) {
        Usuario u = cidadao(id);
        u.setTipo(Usuario.Tipo.FUNCIONARIO);
        u.getPerfis().clear();
        Perfil p = new Perfil();
        p.setCodigo(Perfil.FISCAL);
        u.getPerfis().add(p);
        return u;
    }

    public static Material material(long id, String codigo, Material.Unidade unidade) {
        Material m = new Material();
        m.setId(id);
        m.setCodigo(codigo);
        m.setNome(codigo);
        m.setCategoria(Material.Categoria.RECICLAVEL_SECO);
        m.setUnidadeMedida(unidade);
        m.setAtivo(true);
        return m;
    }

    public static PontoEntrega ponto(long id, double lat, double lon, int raio, Material... materiais) {
        PontoEntrega p = new PontoEntrega();
        p.setId(id);
        p.setCodigo("PEV-" + id);
        p.setNome("Ponto " + id);
        p.setEndereco("Rua Teste");
        Bairro b = new Bairro();
        b.setId(1L);
        b.setNome("Centro");
        p.setBairro(b);
        p.setLatitude(BigDecimal.valueOf(lat));
        p.setLongitude(BigDecimal.valueOf(lon));
        p.setRaioMetros(raio);
        p.setStatus(PontoEntrega.Status.ATIVO);
        p.setAceitaRegistro(true);
        p.setQrToken("TOKENVALIDO" + id + "ABCDEFGHIJKLMNOP");
        for (Material m : materiais) p.getMateriais().add(m);
        return p;
    }

    public static RegraPontuacao regra(Material m, String pontosPorUnidade, Integer limite, Integer periodo) {
        RegraPontuacao r = new RegraPontuacao();
        r.setId(m.getId() * 10);
        r.setCodigo("R-" + m.getCodigo());
        r.setNome("Regra " + m.getCodigo());
        r.setTipoAtividade(RegraPontuacao.TipoAtividade.ENTREGA_MATERIAL);
        r.setMaterial(m);
        r.setPontosPorUnidade(new BigDecimal(pontosPorUnidade));
        r.setLimitePontosPeriodo(limite);
        r.setPeriodoLimiteDias(periodo);
        r.setAtiva(true);
        return r;
    }

    public static Entrega entrega(long id, Usuario u, PontoEntrega p, Entrega.Status status, Material m, String qtd) {
        Entrega e = new Entrega();
        e.setId(id);
        e.setCodigo("ENT-" + id);
        e.setUsuario(u);
        e.setPonto(p);
        e.setStatus(status);
        e.setCriadoEm(Instant.now());
        EntregaItem i = new EntregaItem();
        i.setId(id * 100);
        i.setMaterial(m);
        i.setQuantidadeDeclarada(new BigDecimal(qtd));
        e.adicionarItem(i);
        return e;
    }
}
