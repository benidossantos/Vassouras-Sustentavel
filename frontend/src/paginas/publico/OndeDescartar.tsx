import { useEffect, useState, type FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../../api/cliente';
import type { Bairro, Material, PontoPublico } from '../../api/tipos';
import { useApi } from '../../hooks/useApi';
import { Alerta, CabecalhoPagina, Carregando, SeloDemo, Status, Vazio } from '../../componentes/Ui';
import { MapaPontos } from '../../componentes/MapaPontos';
import { ChipsMateriais } from '../../componentes/ChipsMateriais'; // NOVO: import do componente de chips
import { rotulo } from '../../utilitarios/formato';

// REMOVIDO: const CATEGORIAS = [...]  (só servia ao select "Tipo de resíduo")

interface Resultado { materiais: Material[]; pontos: PontoPublico[] }

export default function OndeDescartar() {
  const [params, setParams] = useSearchParams();
  const termoUrl = params.get('termo') ?? '';          // NOVO: termo lido da URL (usado no effect e em "buscou")
  // REMOVIDO: const categoria = params.get('categoria') ?? '';
  const bairroId = params.get('bairroId') ?? '';
  const materialId = params.get('materialId') ?? '';
  const [termo, setTermo] = useState(termoUrl);        // MODIFICADO: inicia com termoUrl (antes: params.get('termo') ?? '')
  const bairros = useApi<Bairro[]>('/api/publico/bairros');
  const materiais = useApi<Material[]>('/api/publico/materiais'); // NOVO: lista dos 9 materiais para os chips
  const [res, setRes] = useState<Resultado | null>(null);
  const [carregando, setCarregando] = useState(false);
  const [erro, setErro] = useState<string | null>(null);

  // NOVO: true quando há busca por texto ou chip selecionado.
  // Controla se mostramos os cards de material ou só o mapa.
  const buscou = Boolean(termoUrl || materialId);

  // MODIFICADO: agora são 3 caminhos (chip, texto, estado inicial).
  // Antes eram 2 e o estado inicial listava os 9 materiais.
  useEffect(() => {
    setCarregando(true);
    setErro(null);
    let req: Promise<Resultado>;
    if (materialId) {
      // igual ao original: chip selecionado
      req = Promise.all([
        api<Material>(`/api/publico/materiais/${materialId}`),
        api<PontoPublico[]>('/api/publico/pontos', { params: { materialId, bairroId } }),
      ]).then(([m, p]) => ({ materiais: [m], pontos: p }));
    } else if (termoUrl) {
      // MODIFICADO: sem o parâmetro "categoria"
      req = api<Resultado>('/api/publico/onde-descartar', { params: { termo: termoUrl, bairroId } });
    } else {
      // NOVO: estado inicial, só busca os pontos (sem materiais) para mostrar o mapa
      req = api<PontoPublico[]>('/api/publico/pontos', { params: { bairroId } })
        .then((p) => ({ materiais: [], pontos: p }));
    }
    req.then(setRes).catch((e) => setErro(e.message)).finally(() => setCarregando(false));
  }, [termoUrl, bairroId, materialId]); // MODIFICADO: deps (antes: params, categoria, bairroId, materialId)

  const atualizar = (k: string, v: string) => {
    const p = new URLSearchParams(params);
    if (v) p.set(k, v); else p.delete(k);
    if (k !== 'materialId') p.delete('materialId');
    setParams(p);
  };

  // NOVO: chamada pelos chips. Limpa o texto digitado para os dois nunca ficarem ativos juntos.
  // Passar null limpa o filtro.
  const selecionarMaterial = (m: Material | null) => {
    const p = new URLSearchParams(params);
    p.delete('termo');
    setTermo('');
    if (m) p.set('materialId', String(m.id)); else p.delete('materialId');
    setParams(p);
  };

  const enviar = (e: FormEvent) => {
    e.preventDefault();
    atualizar('termo', termo.trim());
  };

  // NOVO: título da lista de pontos muda conforme o estado
  const tituloPontos = !buscou
    ? 'Pontos de entrega'
    : `Pontos que recebem ${res?.materiais.length === 1 ? res.materiais[0].nome.toLowerCase() : 'estes materiais'}`;

  return (
    <>
      {/* MODIFICADO: descrição mais curta */}
      <CabecalhoPagina titulo="Onde descartar?" descricao="Escolha o material e veja onde entregar." foto="/images/praca-barao-2.jpg" />
      <div className="container conteudo-pagina">
        <form className="filtros" onSubmit={enviar} role="search">
          <div className="campo" style={{ flex: 3 }}>
            <label htmlFor="termo">Material</label>
            <input id="termo" value={termo} onChange={(e) => setTermo(e.target.value)} placeholder="Ex.: pilha, óleo, garrafa, celular" />
          </div>
          {/* REMOVIDO: bloco <div className="campo"> com o select "Tipo de resíduo" (redundante com os chips) */}
          <div className="campo">
            <label htmlFor="bairro">Bairro</label>
            <select id="bairro" value={bairroId} onChange={(e) => atualizar('bairroId', e.target.value)}>
              <option value="">Todos</option>
              {(bairros.dados ?? []).map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}
            </select>
          </div>
          <button className="botao" type="submit">Buscar</button>
        </form>

        {/* NOVO: chips logo abaixo da busca */}
        <ChipsMateriais materiais={materiais.dados ?? []} ativoId={materialId} onSelecionar={selecionarMaterial} />

        {erro && <Alerta tipo="erro">{erro}</Alerta>}
        {/* MODIFICADO: só mostra "Buscando…" na 1ª carga (antes: carregando ? <Carregando/> : res && ...).
            Nas seguintes o resultado antigo fica na tela e o mapa não pisca. */}
        {carregando && !res && <Carregando texto="Buscando…" />}

        {res && (
          <>
            {/* MODIFICADO: o bloco de materiais só aparece se houve busca ou chip (buscou).
                Antes aparecia sempre, com os 9 cards no estado inicial. */}
            {buscou && (
              res.materiais.length === 0 ? (
                <Vazio>
                  Nenhum material encontrado para esta busca. Tente outro termo ou <Link to="/minha-conta/solicitacoes/nova">envie uma sugestão</Link> à Prefeitura.
                </Vazio>
              ) : (
                <section aria-label="Orientações de descarte" style={{ margin: '24px 0 28px' }}>
                  {/* MODIFICADO: título "Materiais encontrados" só quando é busca por texto (com chip só há 1 card) */}
                  {!materialId && <h2 style={{ fontSize: '1.3rem' }}>Materiais encontrados ({res.materiais.length})</h2>}
                  <div className="grade grade-2">
                    {res.materiais.map((m) => (
                      <article key={m.id} className="cartao">
                        <div className="linha-entre"><h3>{m.nome}</h3><span className="selo">{rotulo(m.categoria)}</span></div>
                        {m.descricao && <p className="texto-suave">{m.descricao}</p>}
                        <h4 style={{ fontFamily: 'var(--fonte)', fontSize: '0.95rem', marginBottom: 4 }}>Como descartar</h4>
                        <p style={{ fontSize: '0.94rem' }}>{m.orientacoesDescarte || 'Orientações ainda não cadastradas pela Prefeitura.'}</p>
                        {/* MODIFICADO: com chip ativo vira "Limpar filtro"; sem chip, mantém o link original
                            (agora via selecionarMaterial, que também limpa o texto) */}
                        {materialId
                          ? <button className="botao-link" onClick={() => selecionarMaterial(null)}>Limpar filtro</button>
                          : <button className="botao-link" onClick={() => selecionarMaterial(m)}>Ver somente pontos que aceitam {m.nome.toLowerCase()}</button>}
                      </article>
                    ))}
                  </div>
                </section>
              )
            )}

            {/* MODIFICADO: condição (antes: res.materiais.length > 0).
                Agora também aparece no estado inicial, quando materiais é [] */}
            {(!buscou || res.materiais.length > 0) && (
              <section aria-labelledby="t-pontos" style={{ marginTop: buscou ? 0 : 24 }}>
                {/* MODIFICADO: usa tituloPontos */}
                <h2 id="t-pontos" style={{ fontSize: '1.3rem' }}>{tituloPontos} ({res.pontos.length})</h2>
                {res.pontos.length === 0 ? (
                  // MODIFICADO: mensagem se adapta ao estado inicial ("recebe este material" só quando buscou)
                  <Vazio>Nenhum ponto cadastrado{buscou ? ' recebe este material' : ''}{bairroId ? ' neste bairro' : ''}. Consulte a programação da <Link to="/coleta-seletiva">coleta seletiva</Link>.</Vazio>
                ) : (
                  <div className="layout-lateral" style={{ gridTemplateColumns: 'minmax(280px, 420px) 1fr' }}>
                    <div className="pilha" style={{ maxHeight: 520, overflow: 'auto' }}>
                      {res.pontos.map((p) => (
                        <article key={p.id} className="cartao" style={{ padding: 16 }}>
                          <div className="linha-entre"><strong>{p.nome}</strong><Status valor={p.status} /></div>
                          <div className="texto-suave" style={{ fontSize: '0.9rem' }}>{p.endereco} — {p.bairro.nome}</div>
                          {p.horarioFuncionamento && <div style={{ fontSize: '0.9rem' }}>Horário: {p.horarioFuncionamento}</div>}
                          <div style={{ fontSize: '0.85rem', marginTop: 6 }}>Aceita: {p.materiais.map((m) => m.nome).join(', ')}</div>
                          <div className="linha" style={{ marginTop: 8 }}><Link to={`/pontos/${p.id}`}>Detalhes</Link><SeloDemo mostrar={p.dadoDemonstracao} /></div>
                        </article>
                      ))}
                    </div>
                    <MapaPontos pontos={res.pontos} />
                  </div>
                )}
              </section>
            )}
          </>
        )}
      </div>
    </>
  );
}