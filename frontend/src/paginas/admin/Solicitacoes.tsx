import { useEffect, useState } from 'react';
import { api, baixar } from '../../api/cliente';
import type { Bairro, Pagina, Solicitacao } from '../../api/tipos';
import { useApi } from '../../hooks/useApi';
import { Alerta, Carregando, Modal, Paginacao, Status, Vazio } from '../../componentes/Ui';
import { useToast } from '../../componentes/Toast';
import { dataHora, rotulo } from '../../utilitarios/formato';

interface Func { usuarioId: number; nome: string }

export default function Solicitacoes() {
  const [f, setF] = useState({ status: '', tipo: '', bairroId: '', texto: '', pagina: 0 });
  const lista = useApi<Pagina<Solicitacao>>('/api/admin/solicitacoes', f);
  const bairros = useApi<Pagina<Bairro>>('/api/admin/bairros', { tamanho: 200 });
  const [aberta, setAberta] = useState<number | null>(null);
  return (
    <>
      <h1>Solicitações e ocorrências</h1>
      <div className="filtros">
        <div className="campo"><label htmlFor="s-st">Situação</label><select id="s-st" value={f.status} onChange={(e) => setF({ ...f, status: e.target.value, pagina: 0 })}><option value="">Todas</option>{['ABERTA', 'EM_ANALISE', 'EM_ANDAMENTO', 'RESOLVIDA', 'INDEFERIDA', 'CANCELADA'].map((s) => <option key={s} value={s}>{rotulo(s)}</option>)}</select></div>
        <div className="campo"><label htmlFor="s-tp">Tipo</label><select id="s-tp" value={f.tipo} onChange={(e) => setF({ ...f, tipo: e.target.value, pagina: 0 })}><option value="">Todos</option>{['DESCARTE_IRREGULAR', 'PROBLEMA_PONTO', 'SOLICITAR_RECOLHIMENTO', 'SUGERIR_PONTO', 'SUGESTAO'].map((s) => <option key={s} value={s}>{rotulo(s)}</option>)}</select></div>
        <div className="campo"><label htmlFor="s-b">Bairro</label><select id="s-b" value={f.bairroId} onChange={(e) => setF({ ...f, bairroId: e.target.value, pagina: 0 })}><option value="">Todos</option>{(bairros.dados?.conteudo ?? []).map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}</select></div>
        <div className="campo"><label htmlFor="s-t">Protocolo ou título</label><input id="s-t" value={f.texto} onChange={(e) => setF({ ...f, texto: e.target.value, pagina: 0 })} /></div>
      </div>
      {lista.erro && <Alerta tipo="erro">{lista.erro}</Alerta>}
      {lista.carregando && !lista.dados ? <Carregando /> : !lista.dados?.conteudo.length ? <Vazio>Nenhuma solicitação.</Vazio> : (
        <div className="tabela-wrap"><table className="tabela"><thead><tr><th>Protocolo</th><th>Abertura</th><th>Tipo</th><th>Título</th><th>Bairro</th><th>Prioridade</th><th>Responsável</th><th>Situação</th><th></th></tr></thead>
          <tbody>{lista.dados.conteudo.map((s) => (
            <tr key={s.id}><td>{s.protocolo}</td><td>{dataHora(s.criadoEm)}</td><td>{rotulo(s.tipo)}</td><td>{s.titulo}</td><td>{s.bairro ?? '—'}</td><td>{rotulo(s.prioridade)}</td><td>{s.responsavel ?? '—'}</td><td><Status valor={s.status} /></td>
              <td className="acoes"><button className="botao botao-pequeno" onClick={() => setAberta(s.id)}>Abrir</button></td></tr>
          ))}</tbody></table></div>
      )}
      {lista.dados && <Paginacao pagina={lista.dados.pagina} totalPaginas={lista.dados.totalPaginas} aoMudar={(p) => setF({ ...f, pagina: p })} />}
      {aberta && <DetalheSolicitacao id={aberta} aoFechar={() => { setAberta(null); void lista.recarregar(); }} />}
    </>
  );
}

function DetalheSolicitacao({ id, aoFechar }: { id: number; aoFechar: () => void }) {
  const toast = useToast();
  const { dados: s, carregando, setDados } = useApi<Solicitacao>(`/api/admin/solicitacoes/${id}`);
  const funcs = useApi<Func[]>('/api/admin/funcionarios/ativos');
  const [f, setF] = useState({ status: '', prioridade: '', classificacao: '', responsavelId: '', mensagem: '', visivelCidadao: true });
  const [erro, setErro] = useState<string | null>(null);
  useEffect(() => { if (s) setF({ status: s.status, prioridade: s.prioridade, classificacao: s.classificacao ?? '', responsavelId: s.responsavelId ? String(s.responsavelId) : '', mensagem: '', visivelCidadao: true }); }, [s]);
  const salvar = async () => {
    setErro(null);
    try {
      const r = await api<Solicitacao>(`/api/admin/solicitacoes/${id}`, { metodo: 'PATCH', corpo: { ...f, responsavelId: f.responsavelId ? Number(f.responsavelId) : null, mensagem: f.mensagem || null } });
      setDados(r);
      toast('Solicitação atualizada.');
    } catch (e) { setErro((e as Error).message); }
  };
  return (
    <Modal titulo={`Protocolo ${s?.protocolo ?? ''}`} aberto aoFechar={aoFechar} rodape={<button className="botao" onClick={salvar}>Salvar e notificar</button>}>
      {carregando || !s ? <Carregando /> : (
        <>
          {erro && <Alerta tipo="erro">{erro}</Alerta>}
          <dl className="detalhes-grade">
            <dt>Tipo</dt><dd>{rotulo(s.tipo)}</dd><dt>Solicitante</dt><dd>{s.solicitante}</dd><dt>Título</dt><dd>{s.titulo}</dd>
            <dt>Local</dt><dd>{[s.endereco, s.bairro, s.ponto].filter(Boolean).join(' — ') || '—'}</dd><dt>Abertura</dt><dd>{dataHora(s.criadoEm)}</dd>
          </dl>
          <p style={{ whiteSpace: 'pre-line', marginTop: 12 }}>{s.descricao}</p>
          {s.anexos.length > 0 && <p>Anexos: {s.anexos.map((a) => <button key={a.id} className="botao-link" style={{ marginRight: 10 }} onClick={() => baixar(`/api/arquivos/${a.id}`, undefined, a.nomeOriginal)}>{a.nomeOriginal}</button>)}</p>}
          <div className="form-grade">
            <div className="campo"><label htmlFor="ds-s">Situação</label><select id="ds-s" value={f.status} onChange={(e) => setF({ ...f, status: e.target.value })}>{['ABERTA', 'EM_ANALISE', 'EM_ANDAMENTO', 'RESOLVIDA', 'INDEFERIDA', 'CANCELADA'].map((x) => <option key={x} value={x}>{rotulo(x)}</option>)}</select></div>
            <div className="campo"><label htmlFor="ds-p">Prioridade</label><select id="ds-p" value={f.prioridade} onChange={(e) => setF({ ...f, prioridade: e.target.value })}>{['BAIXA', 'NORMAL', 'ALTA', 'URGENTE'].map((x) => <option key={x} value={x}>{rotulo(x)}</option>)}</select></div>
            <div className="campo"><label htmlFor="ds-c">Classificação</label><input id="ds-c" value={f.classificacao} onChange={(e) => setF({ ...f, classificacao: e.target.value })} /></div>
            <div className="campo"><label htmlFor="ds-r">Responsável</label><select id="ds-r" value={f.responsavelId} onChange={(e) => setF({ ...f, responsavelId: e.target.value })}><option value="">—</option>{(funcs.dados ?? []).map((u) => <option key={u.usuarioId} value={u.usuarioId}>{u.nome}</option>)}</select></div>
          </div>
          <div className="campo"><label htmlFor="ds-m">Providência / resposta ao cidadão</label><textarea id="ds-m" value={f.mensagem} onChange={(e) => setF({ ...f, mensagem: e.target.value })} /></div>
          <div className="campo-check"><input id="ds-v" type="checkbox" checked={f.visivelCidadao} onChange={(e) => setF({ ...f, visivelCidadao: e.target.checked })} /><label htmlFor="ds-v">Visível para o cidadão (desmarque para nota interna)</label></div>
          <h3>Histórico</h3>
          <ul className="linha-tempo">{s.historico.map((h) => <li key={h.id}><strong>{dataHora(h.criadoEm)}</strong> · {h.autor}{h.statusNovo && h.statusAnterior !== h.statusNovo && <> · <Status valor={h.statusNovo} /></>}{!h.visivelCidadao && <span className="selo selo-neutro" style={{ marginLeft: 6 }}>interna</span>}{h.mensagem && <div>{h.mensagem}</div>}</li>)}</ul>
        </>
      )}
    </Modal>
  );
}
