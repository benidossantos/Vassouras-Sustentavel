package br.vassouras.sustentavel.unidade;

import br.vassouras.sustentavel.comum.ConflitoException;
import br.vassouras.sustentavel.comum.NegocioException;
import br.vassouras.sustentavel.dominio.*;
import br.vassouras.sustentavel.dto.CatalogoDtos.*;
import br.vassouras.sustentavel.dto.SolicitacaoDtos.*;
import br.vassouras.sustentavel.repositorio.*;
import br.vassouras.sustentavel.seguranca.LimitadorTaxa;
import br.vassouras.sustentavel.servico.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CatalogoColetaSolicitacaoTest {
    @Mock BairroRepository bairros;
    @Mock MaterialRepository materiais;
    @Mock PontoEntregaRepository pontos;
    @Mock AuditoriaService auditoria;
    @Mock RotaRepository rotas;
    @Mock ProgramacaoColetaRepository programacoes;
    @Mock VeiculoRepository veiculos;
    @Mock EquipeRepository equipes;
    @Mock ComunicadoColetaRepository comunicados;
    @Mock RegistroColetaRepository registros;
    @Mock UsuarioRepository usuarios;
    @Mock SolicitacaoRepository solicitacoes;
    @Mock SolicitacaoHistoricoRepository historicos;
    @Mock AnexoRepository anexos;
    @Mock ArquivoService arquivos;
    @Mock NotificacaoService notificacoes;

    CatalogoService catalogo() {
        return new CatalogoService(bairros, materiais, pontos, auditoria);
    }

    @Test
    void codigoDeMaterialDuplicadoGeraConflito() {
        Material outro = Fixtures.material(5, "PAPEL", Material.Unidade.KG);
        when(materiais.findByCodigo("PAPEL")).thenReturn(Optional.of(outro));
        var req = new MaterialRequest("PAPEL", "Papel", Material.Categoria.RECICLAVEL_SECO, null, null, Material.Unidade.KG, null, true);
        assertThatThrownBy(() -> catalogo().salvarMaterial(null, req)).isInstanceOf(ConflitoException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void buscaRetornaSomentePontosQueAceitamOMaterial() {
        Material pilha = Fixtures.material(1, "PILHAS", Material.Unidade.UNIDADE);
        pilha.setNome("Pilhas e baterias");
        pilha.setPalavrasChave("pilha, bateria");
        Material papel = Fixtures.material(2, "PAPEL", Material.Unidade.KG);
        papel.setNome("Papel e papelão");
        when(materiais.findAllByAtivoTrueOrderByNome()).thenReturn(List.of(papel, pilha));
        PontoEntrega aceita = Fixtures.ponto(1, -22.4, -43.6, 100, pilha);
        PontoEntrega naoAceita = Fixtures.ponto(2, -22.4, -43.6, 100, papel);
        when(pontos.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(aceita, naoAceita));
        ResultadoBusca r = catalogo().buscar("pilhas", null, null);
        assertThat(r.materiais()).extracting(MaterialDto::codigo).containsExactly("PILHAS");
        assertThat(r.pontos()).extracting(PontoPublicoDto::id).containsExactly(1L);
    }

    @Test
    void pontoComMaterialInexistenteERejeitado() {
        when(bairros.findById(1L)).thenReturn(Optional.of(new Bairro()));
        when(materiais.findAllById(List.of(1L, 999L))).thenReturn(List.of(Fixtures.material(1, "PAPEL", Material.Unidade.KG)));
        var req = new PontoRequest("PEV-1", "Ponto", PontoEntrega.Tipo.PEV, null, "Rua", 1L, new BigDecimal("-22.4"), new BigDecimal("-43.6"), 100,
                null, null, null, PontoEntrega.ModoValidacao.FUNCIONARIO, true, PontoEntrega.Status.ATIVO, List.of(1L, 999L));
        assertThatThrownBy(() -> catalogo().salvarPonto(null, req)).isInstanceOf(NegocioException.class).hasMessageContaining("materiais");
    }

    @Test
    void programacaoComHorarioInvalido() {
        ColetaService coleta = new ColetaService(rotas, programacoes, veiculos, equipes, comunicados, registros, bairros, materiais, pontos, usuarios, auditoria);
        var req = new ProgramacaoRequest("P1", 1L, 1, LocalTime.of(12, 0), LocalTime.of(8, 0), null, null, ProgramacaoColeta.Status.ATIVA, null, null, null, List.of());
        assertThatThrownBy(() -> coleta.salvarProgramacao(null, req)).isInstanceOf(NegocioException.class).hasMessageContaining("hora");
    }

    SolicitacaoService solicitacaoService() {
        return new SolicitacaoService(solicitacoes, historicos, anexos, usuarios, bairros, pontos, arquivos, notificacoes, auditoria, new LimitadorTaxa());
    }

    @Test
    void solicitacaoRecebeProtocoloEStatusInicial() {
        when(usuarios.findById(1L)).thenReturn(Optional.of(Fixtures.cidadao(1)));
        when(solicitacoes.proximoProtocolo()).thenReturn(42L);
        when(solicitacoes.save(any())).thenAnswer(i -> { Solicitacao s = i.getArgument(0); s.setId(1L); return s; });
        var dto = solicitacaoService().criar(1L, new SolicitacaoRequest(Solicitacao.Tipo.DESCARTE_IRREGULAR, "Lixo na calçada", "Entulho acumulado há dias", null, null, "Rua X", null, null));
        assertThat(dto.protocolo()).matches("VS-\\d{4}-000042");
        assertThat(dto.status()).isEqualTo("ABERTA");
    }

    @Test
    void problemaEmPontoExigePonto() {
        when(usuarios.findById(1L)).thenReturn(Optional.of(Fixtures.cidadao(1)));
        assertThatThrownBy(() -> solicitacaoService().criar(1L, new SolicitacaoRequest(Solicitacao.Tipo.PROBLEMA_PONTO, "Ponto cheio", "O contêiner está lotado", null, null, null, null, null)))
                .isInstanceOf(NegocioException.class);
    }

    @Test
    void finalizarSolicitacaoExigeResposta() {
        Solicitacao s = new Solicitacao();
        s.setId(1L);
        s.setUsuario(Fixtures.cidadao(1));
        s.setStatus(Solicitacao.Status.EM_ANDAMENTO);
        when(solicitacoes.findById(1L)).thenReturn(Optional.of(s));
        when(usuarios.findById(2L)).thenReturn(Optional.of(Fixtures.funcionario(2)));
        assertThatThrownBy(() -> solicitacaoService().atualizar(1L, new AtualizarSolicitacaoRequest(Solicitacao.Status.RESOLVIDA, null, null, null, null, true), 2L))
                .isInstanceOf(NegocioException.class).hasMessageContaining("providência");
    }
}
