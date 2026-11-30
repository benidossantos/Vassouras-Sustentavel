import { useState } from 'react';
import { api } from '../../api/cliente';
import type { Campanha, Noticia, Participacao } from '../../api/tipos';
import { useApi } from '../../hooks/useApi';
import { useAuth } from '../../auth/AuthContext';
import { Carregando, Modal, SeloDemo, Status, Vazio } from '../../componentes/Ui';
import { useToast } from '../../componentes/Toast';
import { data, dataHora, rotulo } from '../../utilitarios/formato';
import { Crud, opcoesEnum } from './Crud';

const IMAGENS = ['/images/praca-barao.jpg', '/images/praca-barao-2.jpg', '/images/laguinho-praca.jpg', '/images/igreja-matriz.jpg', '/images/casa-da-hera.jpg', '/images/bambuzal-casa-da-hera.jpg', '/images/estacao-ferroviaria.jpg', '/images/fazenda-cafe.jpg', '/images/paisagem-rural.jpg'];

export default function Conteudo() {
  const { temPerfil } = useAuth();
  const editor = temPerfil('ADMIN', 'GESTOR_CAMPANHAS');
  const abas = editor ? ['Notícias', 'Campanhas'] : ['Campanhas'];
  const [aba, setAba] = useState(abas[0]);
  const [participacoes, setParticipacoes] = useState<Campanha | null>(null);
  const opImagens = IMAGENS.map((i) => ({ valor: i, rotulo: i.replace('/images/', '') }));
  return (
    <>
      <div className="abas" role="tablist">{abas.map((a) => <button key={a} role="tab" aria-selected={aba === a} className={aba === a ? 'ativo' : ''} onClick={() => setAba(a)}>{a}</button>)}</div>
      {aba === 'Notícias' && (
        <Crud<Noticia> titulo="Notícias" descricao="Notícias, comunicados e conteúdos de educação ambiental. Marque 'Destaque' para exibir na página inicial." endpoint="/api/admin/conteudo/noticias"
          colunas={[{ titulo: 'Título', valor: (n) => <>{n.titulo} <SeloDemo mostrar={n.dadoDemonstracao} /></> }, { titulo: 'Categoria', valor: (n) => rotulo(n.categoria) },
            { titulo: 'Situação', valor: (n) => <Status valor={n.status} /> }, { titulo: 'Publicação', valor: (n) => dataHora(n.publicadoEm) }, { titulo: 'Destaque', valor: (n) => (n.destaqueHome ? 'Sim' : 'Não') }]}
          campos={[{ nome: 'titulo', rotulo: 'Título', obrigatorio: true, cheio: true }, { nome: 'resumo', rotulo: 'Resumo', cheio: true },
            { nome: 'categoria', rotulo: 'Categoria', tipo: 'select', obrigatorio: true, opcoes: opcoesEnum(['NOTICIA', 'EDUCACAO', 'INICIATIVA', 'COMUNICADO'], rotulo) },
            { nome: 'status', rotulo: 'Situação', tipo: 'select', obrigatorio: true, opcoes: opcoesEnum(['RASCUNHO', 'PUBLICADA', 'ARQUIVADA'], rotulo) },
            { nome: 'imagemUrl', rotulo: 'Imagem', tipo: 'select', opcoes: opImagens, ajuda: 'Fotografias armazenadas no projeto.' },
            { nome: 'destaqueHome', rotulo: 'Destaque na página inicial', tipo: 'check' },
            { nome: 'conteudo', rotulo: 'Conteúdo (texto; separe parágrafos com linha em branco)', tipo: 'textarea', obrigatorio: true }]}
          inicial={{ categoria: 'NOTICIA', status: 'RASCUNHO', destaqueHome: false }} paraForm={(n) => ({ ...n })} />
      )}
      {aba === 'Campanhas' && (
        <Crud<Campanha> titulo="Campanhas" descricao="Defina período, pontos por participação e vagas. Os pontos são creditados ao confirmar a participação." endpoint="/api/admin/conteudo/campanhas" filtroTexto={false} podeEditar={editor}
          colunas={[{ titulo: 'Título', valor: (c) => <>{c.titulo} <SeloDemo mostrar={c.dadoDemonstracao} /></> }, { titulo: 'Período', valor: (c) => `${data(c.dataInicio)} – ${data(c.dataFim)}` },
            { titulo: 'Pontos', valor: (c) => c.pontosParticipacao }, { titulo: 'Inscritos', valor: (c) => `${c.inscritos}${c.vagas ? ` / ${c.vagas}` : ''}` }, { titulo: 'Situação', valor: (c) => <Status valor={c.status} /> }]}
          campos={[{ nome: 'titulo', rotulo: 'Título', obrigatorio: true, cheio: true }, { nome: 'resumo', rotulo: 'Resumo', cheio: true },
            { nome: 'dataInicio', rotulo: 'Início', tipo: 'data', obrigatorio: true }, { nome: 'dataFim', rotulo: 'Fim', tipo: 'data', obrigatorio: true },
            { nome: 'pontosParticipacao', rotulo: 'Pontos por participação', tipo: 'numero', obrigatorio: true }, { nome: 'vagas', rotulo: 'Vagas (vazio = ilimitado)', tipo: 'numero' },
            { nome: 'status', rotulo: 'Situação', tipo: 'select', obrigatorio: true, opcoes: opcoesEnum(['RASCUNHO', 'PUBLICADA', 'ENCERRADA', 'CANCELADA'], rotulo) },
            { nome: 'imagemUrl', rotulo: 'Imagem', tipo: 'select', opcoes: opImagens }, { nome: 'destaqueHome', rotulo: 'Destaque na página inicial', tipo: 'check' },
            { nome: 'descricao', rotulo: 'Descrição', tipo: 'textarea' }]}
          inicial={{ status: 'RASCUNHO', pontosParticipacao: 0, destaqueHome: false }} paraForm={(c) => ({ ...c })}
          acoes={(c) => <button className="botao botao-secundario botao-pequeno" onClick={() => setParticipacoes(c)}>Participações</button>} />
      )}
      {participacoes && <Participacoes campanha={participacoes} aoFechar={() => setParticipacoes(null)} />}
    </>
  );
}

function Participacoes({ campanha, aoFechar }: { campanha: Campanha; aoFechar: () => void }) {
  const toast = useToast();
  const { dados, carregando, recarregar } = useApi<Participacao[]>(`/api/admin/conteudo/campanhas/${campanha.id}/participacoes`);
  const acao = async (p: Participacao, a: 'confirmar' | 'cancelar') => {
    try { await api(`/api/admin/conteudo/participacoes/${p.id}/${a}`, { metodo: 'POST' }); toast(a === 'confirmar' ? 'Participação confirmada e pontos creditados.' : 'Inscrição cancelada.'); void recarregar(); } catch (e) { toast((e as Error).message, true); }
  };
  return (
    <Modal titulo={`Participações — ${campanha.titulo}`} aberto aoFechar={aoFechar}>
      {carregando ? <Carregando /> : !dados?.length ? <Vazio>Nenhuma inscrição.</Vazio> : (
        <div className="tabela-wrap"><table className="tabela"><thead><tr><th>Cidadão</th><th>Inscrição</th><th>Situação</th><th></th></tr></thead>
          <tbody>{dados.map((p) => (
            <tr key={p.id}><td>{p.usuarioNome}</td><td>{dataHora(p.criadoEm)}</td><td><Status valor={p.status} /></td>
              <td className="acoes">{p.status === 'INSCRITO' && <span className="linha" style={{ gap: 6, justifyContent: 'flex-end' }}>
                <button className="botao botao-pequeno" onClick={() => acao(p, 'confirmar')}>Confirmar presença</button>
                <button className="botao botao-secundario botao-pequeno" onClick={() => acao(p, 'cancelar')}>Cancelar</button></span>}</td></tr>
          ))}</tbody></table></div>
      )}
    </Modal>
  );
}
