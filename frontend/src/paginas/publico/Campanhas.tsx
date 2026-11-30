import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api } from '../../api/cliente';
import { useApi } from '../../hooks/useApi';
import type { Campanha } from '../../api/tipos';
import { useAuth } from '../../auth/AuthContext';
import { Alerta, CabecalhoPagina, Carregando, SeloDemo, Status, Vazio } from '../../componentes/Ui';
import { data, numero } from '../../utilitarios/formato';

export function Campanhas() {
  const { dados, carregando, erro } = useApi<Campanha[]>('/api/publico/campanhas');
  return (
    <>
      <CabecalhoPagina titulo="Campanhas ambientais" descricao="Mutirões, oficinas e ações de educação ambiental. Inscreva-se e, após a confirmação da sua participação, receba pontos." foto="/images/bambuzal-casa-da-hera.jpg" />
      <div className="container conteudo-pagina">
        {erro && <Alerta tipo="erro">{erro}</Alerta>}
        {carregando ? <Carregando /> : (dados ?? []).length === 0 ? <Vazio>Nenhuma campanha publicada no momento.</Vazio> : (
          <div className="grade grade-3">
            {dados!.map((c) => (
              <article key={c.id} className="cartao cartao-imagem">
                <img src={c.imagemUrl || '/images/casa-da-hera.jpg'} alt="" loading="lazy" />
                <div className="corpo">
                  <div className="linha">{c.vigente ? <span className="selo">Inscrições abertas</span> : <Status valor="ENCERRADA" />}<SeloDemo mostrar={c.dadoDemonstracao} /></div>
                  <h3><Link to={`/campanhas/${c.slug}`}>{c.titulo}</Link></h3>
                  <p className="texto-suave" style={{ margin: 0 }}>{c.resumo}</p>
                  <small>{data(c.dataInicio)} a {data(c.dataFim)} · {c.pontosParticipacao} pontos</small>
                </div>
              </article>
            ))}
          </div>
        )}
      </div>
    </>
  );
}

export function CampanhaDetalhe() {
  const { slug } = useParams();
  const { usuario } = useAuth();
  const navigate = useNavigate();
  const { dados: c, carregando, erro, recarregar } = useApi<Campanha>(`/api/publico/campanhas/${slug}`);
  const [msg, setMsg] = useState<{ tipo: 'erro' | 'sucesso'; texto: string } | null>(null);
  const [ocupado, setOcupado] = useState(false);

  const inscrever = async () => {
    if (!usuario) return navigate(`/entrar?voltar=/campanhas/${slug}`);
    setOcupado(true);
    try {
      await api(`/api/me/campanhas/${c!.id}/inscricao`, { metodo: 'POST' });
      setMsg({ tipo: 'sucesso', texto: 'Inscrição realizada! Os pontos serão creditados após a confirmação da sua participação.' });
      void recarregar();
    } catch (e) {
      setMsg({ tipo: 'erro', texto: (e as Error).message });
    } finally {
      setOcupado(false);
    }
  };

  if (carregando) return <div className="container conteudo-pagina"><Carregando /></div>;
  if (erro || !c) return <div className="container conteudo-pagina"><Alerta tipo="erro">{erro ?? 'Campanha não encontrada.'}</Alerta></div>;
  return (
    <>
      <CabecalhoPagina titulo={c.titulo} descricao={c.resumo} foto={c.imagemUrl} />
      <div className="container conteudo-pagina layout-lateral" style={{ gridTemplateColumns: '1fr 320px' }}>
        <div>
          {c.dadoDemonstracao && <Alerta tipo="aviso">Campanha fictícia, criada apenas para demonstração.</Alerta>}
          {(c.descricao ?? '').split(/\n{2,}/).map((p, i) => <p key={i} style={{ whiteSpace: 'pre-line' }}>{p}</p>)}
        </div>
        <aside className="cartao">
          <dl className="detalhes-grade">
            <dt>Período</dt><dd>{data(c.dataInicio)} a {data(c.dataFim)}</dd>
            <dt>Pontos</dt><dd>{numero(c.pontosParticipacao)} por participação confirmada</dd>
            <dt>Vagas</dt><dd>{c.vagas ? `${c.inscritos} de ${c.vagas}` : 'Sem limite'}</dd>
          </dl>
          {msg && <div style={{ marginTop: 12 }}><Alerta tipo={msg.tipo}>{msg.texto}</Alerta></div>}
          {c.vigente && usuario?.tipo !== 'FUNCIONARIO' && <button className="botao" style={{ marginTop: 14, width: '100%' }} onClick={inscrever} disabled={ocupado}>{usuario ? 'Quero participar' : 'Entre para participar'}</button>}
        </aside>
      </div>
    </>
  );
}
