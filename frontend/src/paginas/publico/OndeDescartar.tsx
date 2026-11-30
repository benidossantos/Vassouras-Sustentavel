import { useEffect, useState, type FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../../api/cliente';
import type { Bairro, Material, PontoPublico } from '../../api/tipos';
import { useApi } from '../../hooks/useApi';
import { Alerta, CabecalhoPagina, Carregando, SeloDemo, Status, Vazio } from '../../componentes/Ui';
import { MapaPontos } from '../../componentes/MapaPontos';
import { rotulo } from '../../utilitarios/formato';

const CATEGORIAS = ['RECICLAVEL_SECO', 'ORGANICO', 'PERIGOSO', 'ELETRONICO', 'OLEO', 'VOLUMOSO', 'OUTRO'];

interface Resultado { materiais: Material[]; pontos: PontoPublico[] }

export default function OndeDescartar() {
  const [params, setParams] = useSearchParams();
  const [termo, setTermo] = useState(params.get('termo') ?? '');
  const categoria = params.get('categoria') ?? '';
  const bairroId = params.get('bairroId') ?? '';
  const materialId = params.get('materialId') ?? '';
  const bairros = useApi<Bairro[]>('/api/publico/bairros');
  const [res, setRes] = useState<Resultado | null>(null);
  const [carregando, setCarregando] = useState(false);
  const [erro, setErro] = useState<string | null>(null);

  useEffect(() => {
    setCarregando(true);
    setErro(null);
    const req = materialId
      ? Promise.all([
          api<Material>(`/api/publico/materiais/${materialId}`),
          api<PontoPublico[]>('/api/publico/pontos', { params: { materialId, bairroId } }),
        ]).then(([m, p]) => ({ materiais: [m], pontos: p }))
      : api<Resultado>('/api/publico/onde-descartar', { params: { termo: params.get('termo'), categoria, bairroId } });
    req.then(setRes).catch((e) => setErro(e.message)).finally(() => setCarregando(false));
  }, [params, categoria, bairroId, materialId]);

  const atualizar = (k: string, v: string) => {
    const p = new URLSearchParams(params);
    if (v) p.set(k, v); else p.delete(k);
    if (k !== 'materialId') p.delete('materialId');
    setParams(p);
  };

  const enviar = (e: FormEvent) => {
    e.preventDefault();
    atualizar('termo', termo.trim());
  };

  return (
    <>
      <CabecalhoPagina titulo="Onde descartar?" descricao="Pesquise um material para saber como descartá-lo corretamente e quais pontos o recebem oficialmente." foto="/images/praca-barao-2.jpg" />
      <div className="container conteudo-pagina">
        <form className="filtros" onSubmit={enviar} role="search">
          <div className="campo" style={{ flex: 3 }}>
            <label htmlFor="termo">Material</label>
            <input id="termo" value={termo} onChange={(e) => setTermo(e.target.value)} placeholder="Ex.: pilha, óleo, garrafa, celular" />
          </div>
          <div className="campo">
            <label htmlFor="categoria">Tipo de resíduo</label>
            <select id="categoria" value={categoria} onChange={(e) => atualizar('categoria', e.target.value)}>
              <option value="">Todos</option>
              {CATEGORIAS.map((c) => <option key={c} value={c}>{rotulo(c)}</option>)}
            </select>
          </div>
          <div className="campo">
            <label htmlFor="bairro">Bairro</label>
            <select id="bairro" value={bairroId} onChange={(e) => atualizar('bairroId', e.target.value)}>
              <option value="">Todos</option>
              {(bairros.dados ?? []).map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}
            </select>
          </div>
          <button className="botao" type="submit">Buscar</button>
        </form>

        {erro && <Alerta tipo="erro">{erro}</Alerta>}
        {carregando ? <Carregando texto="Buscando…" /> : res && (
          <>
            {res.materiais.length === 0 ? (
              <Vazio>
                Nenhum material encontrado para esta busca. Tente outro termo ou <Link to="/minha-conta/solicitacoes/nova">envie uma sugestão</Link> à Prefeitura.
              </Vazio>
            ) : (
              <section aria-labelledby="t-materiais" style={{ marginBottom: 28 }}>
                <h2 id="t-materiais" style={{ fontSize: '1.3rem' }}>Materiais encontrados ({res.materiais.length})</h2>
                <div className="grade grade-2">
                  {res.materiais.map((m) => (
                    <article key={m.id} className="cartao">
                      <div className="linha-entre"><h3>{m.nome}</h3><span className="selo">{rotulo(m.categoria)}</span></div>
                      {m.descricao && <p className="texto-suave">{m.descricao}</p>}
                      <h4 style={{ fontFamily: 'var(--fonte)', fontSize: '0.95rem', marginBottom: 4 }}>Como descartar</h4>
                      <p style={{ fontSize: '0.94rem' }}>{m.orientacoesDescarte || 'Orientações ainda não cadastradas pela Prefeitura.'}</p>
                      <button className="botao-link" onClick={() => atualizar('materialId', String(m.id))}>Ver somente pontos que aceitam {m.nome.toLowerCase()}</button>
                    </article>
                  ))}
                </div>
              </section>
            )}
            {res.materiais.length > 0 && (
              <section aria-labelledby="t-pontos">
                <h2 id="t-pontos" style={{ fontSize: '1.3rem' }}>Pontos que recebem {res.materiais.length === 1 ? res.materiais[0].nome.toLowerCase() : 'estes materiais'} ({res.pontos.length})</h2>
                {res.pontos.length === 0 ? <Vazio>Nenhum ponto cadastrado recebe este material{bairroId ? ' neste bairro' : ''}. Consulte a programação da <Link to="/coleta-seletiva">coleta seletiva</Link>.</Vazio> : (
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
