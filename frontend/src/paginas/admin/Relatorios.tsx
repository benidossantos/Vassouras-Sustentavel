import { useState } from 'react';
import { api, baixar } from '../../api/cliente';
import type { Bairro, Material, Pagina, PontoAdmin } from '../../api/tipos';
import { useApi } from '../../hooks/useApi';
import { Alerta, Carregando, Vazio } from '../../componentes/Ui';
import { useToast } from '../../componentes/Toast';
import { numero } from '../../utilitarios/formato';

interface Definicao { codigo: string; titulo: string; descricao: string }
interface Relatorio { titulo: string; colunas: string[]; linhas: unknown[][]; observacao?: string }

export default function Relatorios() {
  const toast = useToast();
  const defs = useApi<Definicao[]>('/api/admin/relatorios');
  const bairros = useApi<Pagina<Bairro>>('/api/admin/bairros', { tamanho: 200 });
  const materiais = useApi<Pagina<Material>>('/api/admin/materiais', { tamanho: 200 });
  const pontos = useApi<Pagina<PontoAdmin>>('/api/admin/pontos', { tamanho: 200 });
  const [codigo, setCodigo] = useState('');
  const [f, setF] = useState({ inicio: '', fim: '', bairroId: '', materialId: '', pontoId: '' });
  const [rel, setRel] = useState<Relatorio | null>(null);
  const [carregando, setCarregando] = useState(false);
  const [erro, setErro] = useState<string | null>(null);

  const gerar = async () => {
    if (!codigo) return;
    setCarregando(true);
    setErro(null);
    try { setRel(await api<Relatorio>(`/api/admin/relatorios/${codigo}`, { params: f })); } catch (e) { setErro((e as Error).message); } finally { setCarregando(false); }
  };
  const exportar = async (formato: string) => {
    try { await baixar(`/api/admin/relatorios/${codigo}/exportar`, { ...f, formato }, `relatorio.${formato.toLowerCase()}`); } catch (e) { toast((e as Error).message, true); }
  };
  const fmt = (v: unknown) => (typeof v === 'number' ? numero(v, 3) : v === null || v === undefined ? '—' : String(v));

  return (
    <>
      <h1>Relatórios e exportação</h1>
      <p className="texto-suave">Os relatórios respeitam as permissões do seu perfil e a LGPD: nenhum relatório exporta CPF, e dados pessoais aparecem apenas no relatório de cidadãos (administrador geral).</p>
      <div className="filtros">
        <div className="campo" style={{ flex: 2 }}><label htmlFor="r-c">Relatório</label><select id="r-c" value={codigo} onChange={(e) => { setCodigo(e.target.value); setRel(null); }}><option value="">Selecione</option>{(defs.dados ?? []).map((d) => <option key={d.codigo} value={d.codigo}>{d.titulo}</option>)}</select></div>
        <div className="campo"><label htmlFor="r-i">De</label><input id="r-i" type="date" value={f.inicio} onChange={(e) => setF({ ...f, inicio: e.target.value })} /></div>
        <div className="campo"><label htmlFor="r-f">Até</label><input id="r-f" type="date" value={f.fim} onChange={(e) => setF({ ...f, fim: e.target.value })} /></div>
        <div className="campo"><label htmlFor="r-b">Bairro</label><select id="r-b" value={f.bairroId} onChange={(e) => setF({ ...f, bairroId: e.target.value })}><option value="">Todos</option>{(bairros.dados?.conteudo ?? []).map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}</select></div>
        <div className="campo"><label htmlFor="r-m">Material</label><select id="r-m" value={f.materialId} onChange={(e) => setF({ ...f, materialId: e.target.value })}><option value="">Todos</option>{(materiais.dados?.conteudo ?? []).map((m) => <option key={m.id} value={m.id}>{m.nome}</option>)}</select></div>
        <div className="campo"><label htmlFor="r-p">Ponto</label><select id="r-p" value={f.pontoId} onChange={(e) => setF({ ...f, pontoId: e.target.value })}><option value="">Todos</option>{(pontos.dados?.conteudo ?? []).map((p) => <option key={p.id} value={p.id}>{p.nome}</option>)}</select></div>
        <button className="botao" onClick={gerar} disabled={!codigo || carregando}>Gerar</button>
      </div>
      {codigo && <p className="texto-suave">{defs.dados?.find((d) => d.codigo === codigo)?.descricao}</p>}
      {erro && <Alerta tipo="erro">{erro}</Alerta>}
      {carregando ? <Carregando /> : rel && (
        <>
          <div className="linha-entre" style={{ marginBottom: 10 }}>
            <h2 style={{ fontSize: '1.2rem', margin: 0 }}>{rel.titulo} — {rel.linhas.length} registros</h2>
            <span className="linha"><button className="botao botao-secundario botao-pequeno" onClick={() => exportar('CSV')}>Exportar CSV</button><button className="botao botao-secundario botao-pequeno" onClick={() => exportar('XLSX')}>Exportar XLSX</button><button className="botao botao-secundario botao-pequeno" onClick={() => exportar('PDF')}>Exportar PDF</button></span>
          </div>
          {rel.observacao && <Alerta tipo="info">{rel.observacao}</Alerta>}
          {rel.linhas.length === 0 ? <Vazio>Nenhum registro para os filtros informados.</Vazio> : (
            <div className="tabela-wrap" style={{ maxHeight: 520 }}><table className="tabela"><thead><tr>{rel.colunas.map((c) => <th key={c}>{c}</th>)}</tr></thead>
              <tbody>{rel.linhas.slice(0, 500).map((l, i) => <tr key={i}>{l.map((v, j) => <td key={j}>{fmt(v)}</td>)}</tr>)}</tbody></table></div>
          )}
          {rel.linhas.length > 500 && <p className="texto-suave">Exibindo 500 linhas. Exporte para obter todas.</p>}
        </>
      )}
    </>
  );
}
