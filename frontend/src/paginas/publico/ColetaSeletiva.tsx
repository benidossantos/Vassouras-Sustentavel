import { useState } from 'react';
import { useApi } from '../../hooks/useApi';
import type { Bairro, Comunicado, ProgramacaoPublica } from '../../api/tipos';
import { Alerta, CabecalhoPagina, Carregando, Status, Vazio } from '../../componentes/Ui';
import { DIAS_SEMANA, data, hora, rotulo } from '../../utilitarios/formato';

export default function ColetaSeletiva() {
  const [bairroId, setBairroId] = useState('');
  const bairros = useApi<Bairro[]>('/api/publico/bairros');
  const prog = useApi<ProgramacaoPublica[]>('/api/publico/coleta/programacao', { bairroId });
  const comunicados = useApi<Comunicado[]>('/api/publico/coleta/comunicados');
  const porDia = new Map<number, ProgramacaoPublica[]>();
    // NOVO: todos os dias da semana, com domingo por último, para mostrar também os dias sem coleta
  const DIAS = Object.keys(DIAS_SEMANA).map(Number).sort((a, b) => (a || 7) - (b || 7));
  // NOVO: id do dia de hoje, na mesma convenção do DIAS_SEMANA (0 ou 7 para domingo)
  const hojeJs = new Date().getDay();
  const idHoje = hojeJs === 0 && !(0 in DIAS_SEMANA) ? 7 : hojeJs;
  (prog.dados ?? []).forEach((p) => porDia.set(p.diaSemana, [...(porDia.get(p.diaSemana) ?? []), p]));

  return (
    <>
      <CabecalhoPagina titulo="Coleta seletiva" descricao="Confira os bairros atendidos, os dias e horários da coleta, os materiais recolhidos e os comunicados de alteração." foto="/images/fazenda-cafe.jpg" />
      <div className="container conteudo-pagina">
        {(comunicados.dados ?? []).map((c) => (
          <Alerta key={c.id} tipo="aviso"><strong>{c.titulo}</strong>{c.rota && ` — ${c.rota}`}{c.bairro && ` — ${c.bairro}`}<br />{c.mensagem}<br /><small>Válido de {data(c.dataInicio)}{c.dataFim ? ` a ${data(c.dataFim)}` : ''}</small></Alerta>
        ))}
        <div className="filtros">
          <div className="campo" style={{ maxWidth: 380 }}>
            <label htmlFor="c-bairro">Selecione seu bairro</label>
            <select id="c-bairro" value={bairroId} onChange={(e) => setBairroId(e.target.value)}>
              <option value="">Todos os bairros</option>
              {(bairros.dados ?? []).map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}
            </select>
          </div>
        </div>
        {prog.erro && <Alerta tipo="erro">{prog.erro}</Alerta>}
        {prog.carregando ? <Carregando /> : (prog.dados ?? []).length === 0 ? (
          <Vazio>Não há programação de coleta seletiva cadastrada {bairroId ? 'para este bairro' : 'no momento'}. Utilize os pontos de entrega voluntária.</Vazio>
        ) : (
          <ol className="agenda">
            {DIAS.map((dia) => {
              const itens = [...(porDia.get(dia) ?? [])].sort((a, b) => (a.horaInicio ?? '99').localeCompare(b.horaInicio ?? '99'));
              const ehHoje = dia === idHoje;
              return (
                <li key={dia} className={`agenda-dia${ehHoje ? ' agenda-hoje' : ''}${itens.length === 0 ? ' agenda-vazio' : ''}`}>
                  <div className="agenda-data">
                    <span className="agenda-abrev">{DIAS_SEMANA[dia].slice(0, 3)}</span>
                    <span className="agenda-nome">{DIAS_SEMANA[dia]}</span>
                    {ehHoje && <span className="selo">Hoje</span>}
                  </div>
                  <div className="agenda-eventos">
                    {itens.length === 0 ? (
                      <p className="agenda-sem-coleta">Sem coleta seletiva</p>
                    ) : itens.map((p) => (
                      <article key={p.id} className="agenda-evento">
                        <div className="agenda-hora">
                          {p.horaInicio ? hora(p.horaInicio) : 'A definir'}
                          {p.horaInicio && p.horaFim && <small>até {hora(p.horaFim)}</small>}
                        </div>
                        <div className="agenda-info">
                          <div className="linha-entre"><strong>{p.rota}</strong><Status valor={p.status} /></div>
                          <div className="texto-suave" style={{ fontSize: '0.9rem' }}>
                            {rotulo(p.tipoColeta)} · {p.bairros.map((b) => b.nome).join(', ')}
                          </div>
                          <div className="agenda-materiais">
                            {p.materiais.length === 0 ? '—' : p.materiais.map((m) => <span key={m.id} className="selo selo-neutro">{m.nome}</span>)}
                          </div>
                          {p.observacao && <div className="texto-suave" style={{ fontSize: '0.85rem' }}>{p.observacao}</div>}
                        </div>
                      </article>
                    ))}
                  </div>
                </li>
              );
            })}
          </ol>
        )}
        <div className="cartao" style={{ marginTop: 28 }}>
          <h3>Dicas para a coleta</h3>
          <ul className="lista-icones">
            <li>Coloque os recicláveis para fora pouco antes do horário da coleta, em sacos ou caixas separados do lixo comum.</li>
            <li>Embrulhe vidros quebrados em papel grosso e identifique o volume.</li>
            <li>Resíduos especiais (pilhas, lâmpadas, eletrônicos e óleo) devem ser levados a pontos de entrega específicos.</li>
          </ul>
        </div>
      </div>
    </>
  );
}
