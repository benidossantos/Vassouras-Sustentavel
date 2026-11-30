import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useApi } from '../../hooks/useApi';
import type { Noticia, Pagina } from '../../api/tipos';
import { Alerta, CabecalhoPagina, Carregando, Paginacao, SeloDemo, Vazio } from '../../componentes/Ui';
import { data, rotulo } from '../../utilitarios/formato';

export function Noticias() {
  const [pagina, setPagina] = useState(0);
  const [categoria, setCategoria] = useState('');
  const { dados, carregando, erro } = useApi<Pagina<Noticia>>('/api/publico/noticias', { pagina, categoria, tamanho: 9 });
  return (
    <>
      <CabecalhoPagina titulo="Notícias e educação ambiental" descricao="Notícias, comunicados, iniciativas e orientações ambientais da Prefeitura de Vassouras." foto="/images/igreja-matriz.jpg" />
      <div className="container conteudo-pagina">
        <div className="abas" role="tablist">
          {['', 'NOTICIA', 'EDUCACAO', 'INICIATIVA', 'COMUNICADO'].map((c) => (
            <button key={c} role="tab" aria-selected={categoria === c} className={categoria === c ? 'ativo' : ''} onClick={() => { setCategoria(c); setPagina(0); }}>{c ? rotulo(c) : 'Todas'}</button>
          ))}
        </div>
        {erro && <Alerta tipo="erro">{erro}</Alerta>}
        {carregando ? <Carregando /> : (dados?.conteudo ?? []).length === 0 ? <Vazio>Nenhuma publicação nesta categoria.</Vazio> : (
          <div className="grade grade-3">
            {dados!.conteudo.map((n) => (
              <article key={n.id} className="cartao cartao-imagem">
                <img src={n.imagemUrl || '/images/praca-barao-2.jpg'} alt="" loading="lazy" />
                <div className="corpo">
                  <div className="linha"><span className="selo">{rotulo(n.categoria)}</span><SeloDemo mostrar={n.dadoDemonstracao} /></div>
                  <h3><Link to={`/noticias/${n.slug}`}>{n.titulo}</Link></h3>
                  <p className="texto-suave" style={{ margin: 0 }}>{n.resumo}</p>
                  <small className="texto-suave" style={{ marginTop: 'auto' }}>{data(n.publicadoEm)}</small>
                </div>
              </article>
            ))}
          </div>
        )}
        {dados && <Paginacao pagina={dados.pagina} totalPaginas={dados.totalPaginas} aoMudar={setPagina} />}
      </div>
    </>
  );
}

export function NoticiaDetalhe() {
  const { slug } = useParams();
  const { dados: n, carregando, erro } = useApi<Noticia>(`/api/publico/noticias/${slug}`);
  if (carregando) return <div className="container conteudo-pagina"><Carregando /></div>;
  if (erro || !n) return <div className="container conteudo-pagina"><Alerta tipo="erro">{erro ?? 'Notícia não encontrada.'}</Alerta></div>;
  return (
    <article>
      <CabecalhoPagina titulo={n.titulo} descricao={n.resumo} foto={n.imagemUrl}>
        <p style={{ marginTop: 10 }}>{rotulo(n.categoria)} · {data(n.publicadoEm)} {n.dadoDemonstracao && '· Conteúdo de demonstração'}</p>
      </CabecalhoPagina>
      <div className="container conteudo-pagina" style={{ maxWidth: 820 }}>
        {/* Conteúdo renderizado como texto (React escapa HTML), evitando XSS. */}
        {n.conteudo.split(/\n{2,}/).map((par, i) => <p key={i} style={{ whiteSpace: 'pre-line', fontSize: '1.05rem' }}>{par}</p>)}
        <Link to="/noticias" className="botao botao-secundario">Voltar às notícias</Link>
      </div>
    </article>
  );
}
