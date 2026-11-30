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
          <div className="grade grade-2">
            {[...porDia.entries()].sort((a, b) => a[0] - b[0]).map(([dia, itens]) => (
              <section key={dia} className="cartao">
                <h2 style={{ fontSize: '1.2rem' }}>{DIAS_SEMANA[dia]}</h2>
                <div className="pilha">
                  {itens.map((p) => (
                    <div key={p.id} style={{ borderTop: '1px solid var(--borda)', paddingTop: 10 }}>
                      <div className="linha-entre"><strong>{p.rota}</strong><Status valor={p.status} /></div>
                      <div>{p.horaInicio ? `${hora(p.horaInicio)}${p.horaFim ? ` às ${hora(p.horaFim)}` : ''}` : 'Horário não informado'} · {rotulo(p.tipoColeta)}</div>
                      <div className="texto-suave" style={{ fontSize: '0.9rem' }}>Bairros: {p.bairros.map((b) => b.nome).join(', ')}</div>
                      <div style={{ fontSize: '0.9rem' }}>Materiais: {p.materiais.map((m) => m.nome).join(', ') || '—'}</div>
                      {p.observacao && <div className="texto-suave" style={{ fontSize: '0.85rem' }}>{p.observacao}</div>}
                    </div>
                  ))}
                </div>
              </section>
            ))}
          </div>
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
