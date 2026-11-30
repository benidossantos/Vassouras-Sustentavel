import { useState } from 'react';
import { Bar, BarChart, CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { useApi } from '../../hooks/useApi';
import type { Bairro, Material, Pagina, PontoAdmin } from '../../api/tipos';
import { Alerta, Carregando } from '../../componentes/Ui';
import { numero, rotulo } from '../../utilitarios/formato';

interface Serie { rotulo: string; valor: number }
interface Dash {
  cidadaosCadastrados: number; usuariosAtivos30d: number; entregasRegistradas: number; entregasAprovadas: number; entregasRecusadas: number;
  entregasPendentes: number; entregasSuspeitas: number; pontosAtivos: number; bairrosAtendidos: number; pontosDistribuidos: number; pontosResgatados: number;
  participacoesCampanhas: number; solicitacoesPendentes: number;
  quantidadePorMaterial: { material: string; unidade: string; declarada: number; validada: number; pesada: number }[];
  entregasPorMes: Serie[]; pesadoPorMes: Serie[]; entregasPorBairro: Serie[]; entregasPorPonto: Serie[];
  filtros: { inicio: string; fim: string };
}

export default function Dashboard() {
  const [f, setF] = useState({ inicio: '', fim: '', bairroId: '', materialId: '', pontoId: '' });
  const { dados: d, carregando, erro } = useApi<Dash>('/api/admin/dashboard', f);
  const bairros = useApi<Pagina<Bairro>>('/api/admin/bairros', { tamanho: 200 });
  const materiais = useApi<Pagina<Material>>('/api/admin/materiais', { tamanho: 200 });
  const pontos = useApi<Pagina<PontoAdmin>>('/api/admin/pontos', { tamanho: 200 });
  const card = (v: number | undefined, r: string, destaque?: boolean) => (
    <div className="cartao cartao-metrica" style={destaque ? { borderColor: 'var(--mostarda)' } : undefined}><div className="valor">{numero(v)}</div><div className="rotulo">{r}</div></div>
  );
  return (
    <>
      <h1>Dashboard</h1>
      <p className="texto-suave">Indicadores da coleta seletiva, das entregas e da participação. Quantidades declaradas, validadas e pesadas são apresentadas separadamente; nenhum valor estimado é exibido como oficial.</p>
      <div className="filtros">
        <div className="campo"><label htmlFor="d-ini">De</label><input id="d-ini" type="date" value={f.inicio} onChange={(e) => setF({ ...f, inicio: e.target.value })} /></div>
        <div className="campo"><label htmlFor="d-fim">Até</label><input id="d-fim" type="date" value={f.fim} onChange={(e) => setF({ ...f, fim: e.target.value })} /></div>
        <div className="campo"><label htmlFor="d-b">Bairro</label><select id="d-b" value={f.bairroId} onChange={(e) => setF({ ...f, bairroId: e.target.value })}><option value="">Todos</option>{(bairros.dados?.conteudo ?? []).map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}</select></div>
        <div className="campo"><label htmlFor="d-m">Material</label><select id="d-m" value={f.materialId} onChange={(e) => setF({ ...f, materialId: e.target.value })}><option value="">Todos</option>{(materiais.dados?.conteudo ?? []).map((m) => <option key={m.id} value={m.id}>{m.nome}</option>)}</select></div>
        <div className="campo"><label htmlFor="d-p">Ponto</label><select id="d-p" value={f.pontoId} onChange={(e) => setF({ ...f, pontoId: e.target.value })}><option value="">Todos</option>{(pontos.dados?.conteudo ?? []).map((p) => <option key={p.id} value={p.id}>{p.nome}</option>)}</select></div>
      </div>
      {erro && <Alerta tipo="erro">{erro}</Alerta>}
      {carregando && !d ? <Carregando /> : d && (
        <>
          <p className="texto-suave" style={{ fontSize: '0.85rem' }}>Período considerado: {d.filtros.inicio} a {d.filtros.fim}</p>
          <div className="grade grade-4" style={{ marginBottom: 20 }}>
            {card(d.cidadaosCadastrados, 'cidadãos cadastrados')}
            {card(d.usuariosAtivos30d, 'usuários ativos (30 dias)')}
            {card(d.entregasRegistradas, 'entregas registradas')}
            {card(d.entregasAprovadas, 'entregas aprovadas')}
            {card(d.entregasRecusadas, 'entregas recusadas')}
            {card(d.entregasPendentes, 'aguardando validação', d.entregasPendentes > 0)}
            {card(d.entregasSuspeitas, 'marcadas como suspeitas', d.entregasSuspeitas > 0)}
            {card(d.pontosAtivos, 'pontos de entrega ativos')}
            {card(d.bairrosAtendidos, 'bairros atendidos')}
            {card(d.pontosDistribuidos, 'pontos distribuídos (líquido)')}
            {card(d.pontosResgatados, 'pontos resgatados')}
            {card(d.participacoesCampanhas, 'participações em campanhas')}
            {card(d.solicitacoesPendentes, 'solicitações pendentes', d.solicitacoesPendentes > 0)}
          </div>
          <div className="grade grade-2">
            <div className="cartao"><h3>Entregas por mês</h3><div className="grafico"><ResponsiveContainer><LineChart data={d.entregasPorMes}><CartesianGrid strokeDasharray="3 3" /><XAxis dataKey="rotulo" /><YAxis allowDecimals={false} /><Tooltip /><Line dataKey="valor" name="Entregas" stroke="#0d5b3f" strokeWidth={2} /></LineChart></ResponsiveContainer></div></div>
            <div className="cartao"><h3>Quantidade pesada por mês (kg)</h3><div className="grafico"><ResponsiveContainer><BarChart data={d.pesadoPorMes}><CartesianGrid strokeDasharray="3 3" /><XAxis dataKey="rotulo" /><YAxis /><Tooltip /><Bar dataKey="valor" name="Pesado (kg)" fill="#3d9a6a" /></BarChart></ResponsiveContainer></div></div>
            <div className="cartao"><h3>Entregas por bairro</h3><div className="grafico"><ResponsiveContainer><BarChart data={d.entregasPorBairro} layout="vertical"><CartesianGrid strokeDasharray="3 3" /><XAxis type="number" allowDecimals={false} /><YAxis type="category" dataKey="rotulo" width={140} /><Tooltip /><Bar dataKey="valor" name="Entregas" fill="#e9a63c" /></BarChart></ResponsiveContainer></div></div>
            <div className="cartao"><h3>Entregas por ponto</h3><div className="grafico"><ResponsiveContainer><BarChart data={d.entregasPorPonto} layout="vertical"><CartesianGrid strokeDasharray="3 3" /><XAxis type="number" allowDecimals={false} /><YAxis type="category" dataKey="rotulo" width={160} /><Tooltip /><Bar dataKey="valor" name="Entregas" fill="#1b63b8" /></BarChart></ResponsiveContainer></div></div>
          </div>
          <div className="cartao" style={{ marginTop: 20 }}>
            <h3>Quantidade de resíduos por material</h3>
            <div className="grafico"><ResponsiveContainer><BarChart data={d.quantidadePorMaterial}><CartesianGrid strokeDasharray="3 3" /><XAxis dataKey="material" /><YAxis /><Tooltip /><Legend /><Bar dataKey="declarada" name="Declarada" fill="#c8d3cb" /><Bar dataKey="validada" name="Validada" fill="#3d9a6a" /><Bar dataKey="pesada" name="Pesada (kg)" fill="#0d5b3f" /></BarChart></ResponsiveContainer></div>
            <div className="tabela-wrap" style={{ marginTop: 12 }}>
              <table className="tabela"><thead><tr><th>Material</th><th>Unidade</th><th>Declarada</th><th>Validada</th><th>Pesada (kg)</th></tr></thead>
                <tbody>{d.quantidadePorMaterial.map((q) => <tr key={q.material}><td>{q.material}</td><td>{rotulo(q.unidade)}</td><td>{numero(q.declarada, 3)}</td><td>{numero(q.validada, 3)}</td><td>{numero(q.pesada, 3)}</td></tr>)}</tbody></table>
            </div>
            <p className="texto-suave" style={{ fontSize: '0.82rem', marginTop: 8 }}>Declarada: informada pelo cidadão no registro. Validada: conferida por funcionário. Pesada: balança e registros oficiais de pesagem.</p>
          </div>
        </>
      )}
    </>
  );
}
