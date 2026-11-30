import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useApi } from '../../hooks/useApi';
import type { Bairro, Material, PontoPublico } from '../../api/tipos';
import { MapaPontos } from '../../componentes/MapaPontos';
import { Alerta, CabecalhoPagina, Carregando, SeloDemo, Status, Vazio } from '../../componentes/Ui';

export default function Mapa() {
  const [bairroId, setBairroId] = useState('');
  const [materialId, setMaterialId] = useState('');
  const [somenteAtivos, setSomenteAtivos] = useState(false);
  const bairros = useApi<Bairro[]>('/api/publico/bairros');
  const materiais = useApi<Material[]>('/api/publico/materiais');
  const pontos = useApi<PontoPublico[]>('/api/publico/pontos', { bairroId, materialId, somenteAtivos });

  return (
    <>
      <CabecalhoPagina titulo="Mapa de pontos de entrega" descricao="Consulte os pontos de entrega voluntária, ecopontos e parceiros, com materiais aceitos, horários e situação de funcionamento." foto="/images/estacao-ferroviaria.jpg" />
      <div className="container conteudo-pagina">
        <div className="filtros">
          <div className="campo">
            <label htmlFor="f-bairro">Bairro</label>
            <select id="f-bairro" value={bairroId} onChange={(e) => setBairroId(e.target.value)}>
              <option value="">Todos os bairros</option>
              {(bairros.dados ?? []).map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}
            </select>
          </div>
          <div className="campo">
            <label htmlFor="f-material">Material</label>
            <select id="f-material" value={materialId} onChange={(e) => setMaterialId(e.target.value)}>
              <option value="">Todos os materiais</option>
              {(materiais.dados ?? []).map((m) => <option key={m.id} value={m.id}>{m.nome}</option>)}
            </select>
          </div>
          <div className="campo-check" style={{ marginBottom: 10 }}>
            <input id="f-ativos" type="checkbox" checked={somenteAtivos} onChange={(e) => setSomenteAtivos(e.target.checked)} />
            <label htmlFor="f-ativos">Somente pontos ativos</label>
          </div>
        </div>
        {pontos.erro && <Alerta tipo="erro">{pontos.erro}</Alerta>}
        {pontos.carregando ? <Carregando /> : (
          <>
            <MapaPontos pontos={pontos.dados ?? []} />
            <h2 style={{ fontSize: '1.3rem', marginTop: 28 }}>{pontos.dados?.length ?? 0} pontos encontrados</h2>
            {(pontos.dados ?? []).length === 0 ? <Vazio>Nenhum ponto encontrado com estes filtros.</Vazio> : (
              <div className="tabela-wrap">
                <table className="tabela">
                  <thead><tr><th>Ponto</th><th>Endereço</th><th>Bairro</th><th>Horário</th><th>Materiais aceitos</th><th>Situação</th></tr></thead>
                  <tbody>
                    {(pontos.dados ?? []).map((p) => (
                      <tr key={p.id}>
                        <td><Link to={`/pontos/${p.id}`}>{p.nome}</Link> <SeloDemo mostrar={p.dadoDemonstracao} /></td>
                        <td>{p.endereco}</td>
                        <td>{p.bairro.nome}</td>
                        <td>{p.horarioFuncionamento ?? '—'}</td>
                        <td>{p.materiais.map((m) => m.nome).join(', ')}</td>
                        <td><Status valor={p.status} /></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </>
        )}
      </div>
    </>
  );
}
