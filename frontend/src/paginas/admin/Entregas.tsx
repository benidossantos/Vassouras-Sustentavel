import { useEffect, useState } from 'react';
import { api } from '../../api/cliente';
import type { Bairro, Pagina } from '../../api/tipos';
import { useApi } from '../../hooks/useApi';
import { Alerta, Carregando, Modal, Paginacao, Status, Vazio } from '../../componentes/Ui';
import { useToast } from '../../componentes/Toast';
import { dataHora, numero, rotulo } from '../../utilitarios/formato';

interface Item { id: number; materialId: number; material: string; unidade: string; quantidadeDeclarada: number; quantidadeValidada?: number; pontos: number }
interface EntregaAdmin {
  id: number; codigo: string; usuarioId: number; usuarioNome: string; pontoId: number; ponto: string; bairro: string; modoValidacao: string; status: string;
  suspeita: boolean; motivosSuspeita?: string; latitude?: number; longitude?: number; precisaoMetros?: number; distanciaMetros?: number; pontosCreditados: number; criadoEm: string; itens: Item[];
}
interface Detalhe { entrega: EntregaAdmin; validacoes: { id: number; validador: string; decisao: string; justificativa?: string; criadoEm: string }[]; pesagens: { id: number; material: string; pesoKg: number; responsavel: string; equipamento?: string; criadoEm: string }[] }

export default function Entregas() {
  const [f, setF] = useState({ status: 'PENDENTE', suspeita: '', bairroId: '', inicio: '', fim: '', texto: '', pagina: 0 });
  const lista = useApi<Pagina<EntregaAdmin>>('/api/admin/entregas', f);
  const bairros = useApi<Pagina<Bairro>>('/api/admin/bairros', { tamanho: 200 });
  const [aberta, setAberta] = useState<number | null>(null);
  return (
    <>
      <h1>Entregas e validações</h1>
      <p className="texto-suave">Aprove, recuse ou envie para revisão. Os pontos são creditados uma única vez, na aprovação, com base na quantidade validada.</p>
      <div className="filtros">
        <div className="campo"><label htmlFor="e-s">Situação</label><select id="e-s" value={f.status} onChange={(e) => setF({ ...f, status: e.target.value, pagina: 0 })}><option value="">Todas</option>{['PENDENTE', 'EM_REVISAO', 'APROVADA', 'RECUSADA', 'ESTORNADA'].map((s) => <option key={s} value={s}>{rotulo(s)}</option>)}</select></div>
        <div className="campo"><label htmlFor="e-sus">Suspeita</label><select id="e-sus" value={f.suspeita} onChange={(e) => setF({ ...f, suspeita: e.target.value, pagina: 0 })}><option value="">Todas</option><option value="true">Somente suspeitas</option><option value="false">Sem suspeita</option></select></div>
        <div className="campo"><label htmlFor="e-b">Bairro</label><select id="e-b" value={f.bairroId} onChange={(e) => setF({ ...f, bairroId: e.target.value, pagina: 0 })}><option value="">Todos</option>{(bairros.dados?.conteudo ?? []).map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}</select></div>
        <div className="campo"><label htmlFor="e-i">De</label><input id="e-i" type="date" value={f.inicio} onChange={(e) => setF({ ...f, inicio: e.target.value, pagina: 0 })} /></div>
        <div className="campo"><label htmlFor="e-f">Até</label><input id="e-f" type="date" value={f.fim} onChange={(e) => setF({ ...f, fim: e.target.value, pagina: 0 })} /></div>
        <div className="campo"><label htmlFor="e-t">Código ou cidadão</label><input id="e-t" value={f.texto} onChange={(e) => setF({ ...f, texto: e.target.value, pagina: 0 })} /></div>
      </div>
      {lista.erro && <Alerta tipo="erro">{lista.erro}</Alerta>}
      {lista.carregando && !lista.dados ? <Carregando /> : !(lista.dados?.conteudo.length) ? <Vazio>Nenhuma entrega com estes filtros.</Vazio> : (
        <div className="tabela-wrap">
          <table className="tabela">
            <thead><tr><th>Código</th><th>Data</th><th>Cidadão</th><th>Ponto</th><th>Materiais</th><th>Distância</th><th>Situação</th><th></th></tr></thead>
            <tbody>
              {lista.dados.conteudo.map((e) => (
                <tr key={e.id}>
                  <td>{e.codigo}</td><td>{dataHora(e.criadoEm)}</td><td>{e.usuarioNome}</td><td>{e.ponto}<div className="texto-suave" style={{ fontSize: '0.8rem' }}>{e.bairro}</div></td>
                  <td>{e.itens.map((i) => `${i.material} ${numero(i.quantidadeDeclarada, 3)}`).join('; ')}</td>
                  <td>{e.distanciaMetros != null ? `${numero(e.distanciaMetros)} m` : '—'}</td>
                  <td><Status valor={e.status} />{e.suspeita && <div><span className="selo selo-perigo" style={{ marginTop: 4 }}>Suspeita</span></div>}</td>
                  <td className="acoes"><button className="botao botao-pequeno" onClick={() => setAberta(e.id)}>{['PENDENTE', 'EM_REVISAO'].includes(e.status) ? 'Validar' : 'Detalhes'}</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {lista.dados && <Paginacao pagina={lista.dados.pagina} totalPaginas={lista.dados.totalPaginas} aoMudar={(p) => setF({ ...f, pagina: p })} />}
      {aberta && <DetalheEntrega id={aberta} aoFechar={() => { setAberta(null); void lista.recarregar(); }} />}
    </>
  );
}

function DetalheEntrega({ id, aoFechar }: { id: number; aoFechar: () => void }) {
  const toast = useToast();
  const { dados, carregando, erro, setDados } = useApi<Detalhe>(`/api/admin/entregas/${id}`);
  const [qtd, setQtd] = useState<Record<number, string>>({});
  const [justificativa, setJustificativa] = useState('');
  const [pesagem, setPesagem] = useState({ materialId: '', pesoKg: '', equipamento: '' });
  const [msg, setMsg] = useState<string | null>(null);
  const [ocupado, setOcupado] = useState(false);

  useEffect(() => {
    if (dados) setQtd(Object.fromEntries(dados.entrega.itens.map((i) => [i.id, String(i.quantidadeValidada ?? i.quantidadeDeclarada)])));
  }, [dados]);

  const executar = async (fn: () => Promise<Detalhe | unknown>, sucesso: string) => {
    setMsg(null);
    setOcupado(true);
    try {
      const r = await fn();
      if (r && typeof r === 'object' && 'entrega' in (r as object)) setDados(r as Detalhe);
      toast(sucesso);
      return true;
    } catch (e) {
      setMsg((e as Error).message);
      return false;
    } finally {
      setOcupado(false);
    }
  };

  const validar = (decisao: 'APROVAR' | 'RECUSAR' | 'REVISAO') => executar(() => api(`/api/admin/entregas/${id}/validacao`, {
    metodo: 'POST', corpo: { decisao, justificativa: justificativa || null, itens: Object.entries(qtd).map(([itemId, q]) => ({ itemId: Number(itemId), quantidadeValidada: Number(q.replace(',', '.')) })) },
  }), decisao === 'APROVAR' ? 'Entrega aprovada.' : decisao === 'RECUSAR' ? 'Entrega recusada.' : 'Enviada para revisão.');

  const registrarPesagem = async () => {
    const ok = await executar(() => api(`/api/admin/entregas/${id}/pesagens`, { metodo: 'POST', corpo: { materialId: Number(pesagem.materialId), pesoKg: Number(pesagem.pesoKg.replace(',', '.')), equipamento: pesagem.equipamento || null } }), 'Pesagem registrada.');
    if (ok) {
      const d = await api<Detalhe>(`/api/admin/entregas/${id}`);
      setDados(d);
      const item = d.entrega.itens.find((i) => String(i.materialId) === pesagem.materialId);
      if (item && item.unidade === 'KG') setQtd((q) => ({ ...q, [item.id]: pesagem.pesoKg }));
      setPesagem({ materialId: '', pesoKg: '', equipamento: '' });
    }
  };

  const estornar = () => {
    if (justificativa.trim().length < 5) return setMsg('Informe a justificativa do estorno (mínimo 5 caracteres).');
    void executar(() => api(`/api/admin/entregas/${id}/estorno`, { metodo: 'POST', corpo: { justificativa } }), 'Pontos estornados.');
  };

  const e = dados?.entrega;
  const pendente = e && ['PENDENTE', 'EM_REVISAO'].includes(e.status);
  return (
    <Modal titulo={`Entrega ${e?.codigo ?? ''}`} aberto aoFechar={aoFechar}>
      {carregando && !dados ? <Carregando /> : erro ? <Alerta tipo="erro">{erro}</Alerta> : e && (
        <>
          {msg && <Alerta tipo="erro">{msg}</Alerta>}
          {e.suspeita && <Alerta tipo="aviso"><strong>Entrega suspeita:</strong> {e.motivosSuspeita}</Alerta>}
          <dl className="detalhes-grade">
            <dt>Situação</dt><dd><Status valor={e.status} /></dd>
            <dt>Cidadão</dt><dd>{e.usuarioNome} (ID {e.usuarioId})</dd>
            <dt>Ponto</dt><dd>{e.ponto} — {e.bairro}</dd>
            <dt>Validação exigida</dt><dd>{rotulo(e.modoValidacao)}</dd>
            <dt>Registro</dt><dd>{dataHora(e.criadoEm)}</dd>
            <dt>Localização</dt><dd>{e.latitude}, {e.longitude} · distância {numero(e.distanciaMetros)} m · precisão {e.precisaoMetros != null ? `${numero(e.precisaoMetros)} m` : 'não informada'}</dd>
            <dt>Pontos creditados</dt><dd>{numero(e.pontosCreditados)}</dd>
          </dl>
          <h3 style={{ marginTop: 16 }}>Itens</h3>
          <div className="tabela-wrap">
            <table className="tabela">
              <thead><tr><th>Material</th><th>Declarada</th><th>Validada</th><th>Pontos</th></tr></thead>
              <tbody>
                {e.itens.map((i) => (
                  <tr key={i.id}>
                    <td>{i.material}</td>
                    <td>{numero(i.quantidadeDeclarada, 3)} {rotulo(i.unidade)}</td>
                    <td>{pendente ? (
                      <><label htmlFor={`v-${i.id}`} className="sr-only">Quantidade validada de {i.material}</label>
                        <input id={`v-${i.id}`} inputMode="decimal" value={qtd[i.id] ?? ''} onChange={(ev) => setQtd({ ...qtd, [i.id]: ev.target.value })} style={{ width: 110 }} /></>
                    ) : i.quantidadeValidada != null ? `${numero(i.quantidadeValidada, 3)} ${rotulo(i.unidade)}` : '—'}</td>
                    <td>{i.pontos || '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {pendente && (
            <div className="cartao" style={{ marginTop: 16, boxShadow: 'none' }}>
              <h3>Registrar pesagem</h3>
              <div className="form-grade">
                <div className="campo"><label htmlFor="p-m">Material</label><select id="p-m" value={pesagem.materialId} onChange={(ev) => setPesagem({ ...pesagem, materialId: ev.target.value })}><option value="">Selecione</option>{e.itens.map((i) => <option key={i.materialId} value={i.materialId}>{i.material}</option>)}</select></div>
                <div className="campo"><label htmlFor="p-k">Peso (kg)</label><input id="p-k" inputMode="decimal" value={pesagem.pesoKg} onChange={(ev) => setPesagem({ ...pesagem, pesoKg: ev.target.value })} /></div>
                <div className="campo"><label htmlFor="p-eq">Equipamento</label><input id="p-eq" value={pesagem.equipamento} onChange={(ev) => setPesagem({ ...pesagem, equipamento: ev.target.value })} /></div>
              </div>
              <button className="botao botao-secundario botao-pequeno" disabled={!pesagem.materialId || !pesagem.pesoKg || ocupado} onClick={registrarPesagem}>Registrar pesagem</button>
            </div>
          )}

          {dados!.pesagens.length > 0 && (<><h3 style={{ marginTop: 16 }}>Pesagens</h3><ul>{dados!.pesagens.map((p) => <li key={p.id}>{p.material}: {numero(p.pesoKg, 3)} kg — {p.responsavel} — {dataHora(p.criadoEm)}{p.equipamento && ` (${p.equipamento})`}</li>)}</ul></>)}
          {dados!.validacoes.length > 0 && (<><h3 style={{ marginTop: 16 }}>Histórico de validações</h3><ul className="linha-tempo">{dados!.validacoes.map((v) => <li key={v.id}><strong>{dataHora(v.criadoEm)}</strong> · <Status valor={v.decisao} /> · {v.validador}{v.justificativa && <div>{v.justificativa}</div>}</li>)}</ul></>)}

          {(pendente || e.status === 'APROVADA') && (
            <div className="campo" style={{ marginTop: 16 }}>
              <label htmlFor="just">Justificativa {pendente ? '(obrigatória para recusa e para aprovar entregas suspeitas)' : '(obrigatória para estorno)'}</label>
              <textarea id="just" value={justificativa} onChange={(ev) => setJustificativa(ev.target.value)} />
            </div>
          )}
          <div className="linha" style={{ justifyContent: 'flex-end' }}>
            {pendente && <>
              <button className="botao botao-secundario" disabled={ocupado} onClick={() => validar('REVISAO')}>Enviar para revisão</button>
              <button className="botao botao-perigo" disabled={ocupado} onClick={() => validar('RECUSAR')}>Recusar</button>
              <button className="botao" disabled={ocupado} onClick={() => validar('APROVAR')}>Aprovar e creditar</button>
            </>}
            {e.status === 'APROVADA' && <button className="botao botao-perigo" disabled={ocupado} onClick={estornar}>Estornar pontos</button>}
          </div>
        </>
      )}
    </Modal>
  );
}
