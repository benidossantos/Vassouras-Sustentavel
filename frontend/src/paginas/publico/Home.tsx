import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useApi } from '../../hooks/useApi';
import type { Campanha, Material, Noticia, Pagina, PontoPublico, Recompensa } from '../../api/tipos';
import { MapaPontos } from '../../componentes/MapaPontos';
import { Carregando, SeloDemo } from '../../componentes/Ui';
import { IconeBusca, IconeCaminhao, IconeEstrela, IconeMapa, IconeMegafone, IconeQr } from '../../componentes/Icones';
import { data, numero, rotulo } from '../../utilitarios/formato';

const SUGESTOES = ['Óleo de cozinha', 'Pilhas', 'Garrafa PET', 'Celular velho', 'Lâmpada', 'Caixa de papelão'];

export default function Home() {
  const navigate = useNavigate();
  const [termo, setTermo] = useState('');
  const pontos = useApi<PontoPublico[]>('/api/publico/pontos');
  const materiais = useApi<Material[]>('/api/publico/materiais');
  const noticias = useApi<Pagina<Noticia>>('/api/publico/noticias', { tamanho: 3 });
  const campanhas = useApi<Campanha[]>('/api/publico/campanhas');
  const recompensas = useApi<Recompensa[]>('/api/publico/recompensas');
  const indicadores = useApi<Record<string, number>>('/api/publico/indicadores');

  const buscar = (e?: FormEvent, t = termo) => {
    e?.preventDefault();
    navigate(`/onde-descartar${t.trim() ? `?termo=${encodeURIComponent(t.trim())}` : ''}`);
  };

  const ativos = (pontos.dados ?? []).filter((p) => p.status === 'ATIVO');

  return (
    <>
      {/* 2-3. Banner principal com busca */}
      <section className="hero" aria-labelledby="titulo-hero">
        <img className="fundo" src="/images/praca-barao.jpg" alt="Praça Barão de Campo Belo, no centro histórico de Vassouras" />
        <div className="container">
          <span className="sobretitulo" style={{ color: '#bfe3cb' }}>Prefeitura Municipal de Vassouras</span>
          <h1 id="titulo-hero">Vassouras Sustentável: a cidade histórica que cuida do seu futuro</h1>
          <p className="lead">Descubra onde descartar cada resíduo, consulte os dias da coleta seletiva, registre suas entregas e acumule pontos que viram benefícios. Tudo em um só lugar, para toda a população.</p>
          <form className="busca-destaque" role="search" onSubmit={buscar} aria-label="Onde descartar?">
            <label htmlFor="busca-home" className="sr-only">Onde descartar? Digite um material</label>
            <input id="busca-home" value={termo} onChange={(e) => setTermo(e.target.value)} placeholder="Onde descartar? Ex.: óleo de cozinha, pilhas, garrafa PET" />
            <button className="botao" type="submit"><span style={{ width: 18, display: 'inline-flex' }}><IconeBusca /></span> Buscar</button>
          </form>
          <div className="sugestoes" aria-label="Sugestões de busca">
            {SUGESTOES.map((s) => <button key={s} type="button" onClick={() => buscar(undefined, s)}>{s}</button>)}
          </div>
        </div>
        <span className="credito-foto">Foto: PedroBDoprattsen / Wikimedia Commons (CC BY-SA 4.0)</span>
      </section>

      {/* 4. Acesso rápido */}
      <section className="acesso-rapido" aria-label="Acesso rápido">
        <div className="container grade grade-3">
          {[
            { to: '/onde-descartar', t: 'Onde descartar?', d: 'Pesquise o material e veja os locais que oficialmente o recebem.', i: <IconeBusca /> },
            { to: '/mapa', t: 'Mapa de pontos', d: 'Pontos de entrega, horários, materiais aceitos e situação.', i: <IconeMapa /> },
            { to: '/coleta-seletiva', t: 'Coleta seletiva', d: 'Dias, horários e materiais recolhidos no seu bairro.', i: <IconeCaminhao /> },
            { to: '/registrar-entrega', t: 'Registrar entrega', d: 'Leia o QR Code do ponto e registre o que você entregou.', i: <IconeQr /> },
            { to: '/recompensas', t: 'Pontos e recompensas', d: 'Veja como pontuar e o que pode ser resgatado.', i: <IconeEstrela /> },
            { to: '/minha-conta/solicitacoes/nova', t: 'Solicitações', d: 'Informe descarte irregular, problemas ou sugira novos pontos.', i: <IconeMegafone /> },
          ].map((c) => (
            <Link key={c.to} to={c.to} className="cartao">
              <span className="icone-circulo">{c.i}</span>
              <span><h3>{c.t}</h3><span className="texto-suave">{c.d}</span></span>
            </Link>
          ))}
        </div>
      </section>

      {/* 5. Como funciona */}
      <section className="secao" id="como-funciona">
        <div className="container faixa-foto">
          <div>
            <span className="sobretitulo">Como funciona</span>
            <h2>Separe, entregue e acompanhe sua contribuição</h2>
            <p className="texto-suave">A reciclagem começa em casa. Quando o material chega limpo e separado, ele retorna à cadeia produtiva, gera trabalho e renda e deixa de ocupar o aterro.</p>
            <div className="pilha passos" style={{ gap: 22, marginTop: 24 }}>
              <div className="passo"><h3>Separe em casa</h3><p className="texto-suave">Recicláveis secos (papel, plástico, vidro e metal) limpos e secos; orgânicos à parte; resíduos especiais, como pilhas, lâmpadas, eletrônicos e óleo, nunca no lixo comum.</p></div>
              <div className="passo"><h3>Leve a um ponto de entrega</h3><p className="texto-suave">Use a busca ou o mapa para encontrar um ponto que aceite o seu material. Cada ponto mostra somente os materiais oficialmente aceitos.</p></div>
              <div className="passo"><h3>Registre com o QR Code</h3><p className="texto-suave">No ponto, leia o QR Code com o celular, autorize a localização e informe os materiais. O QR Code só identifica o local.</p></div>
              <div className="passo"><h3>Ganhe pontos após a validação</h3><p className="texto-suave">Um funcionário confere a entrega (e, quando necessário, faz a pesagem). Só então os pontos são creditados no seu extrato.</p></div>
            </div>
            <Link to="/cadastro" className="botao" style={{ marginTop: 18 }}>Quero participar</Link>
          </div>
          <figure>
            <img src="/images/laguinho-praca.jpg" alt="Laguinho arborizado na Praça Barão de Campo Belo" loading="lazy" />
            <figcaption>Praça Barão de Campo Belo. Foto: Eduardo P / Wikimedia Commons (CC BY-SA 3.0)</figcaption>
          </figure>
        </div>
      </section>

      {/* 6. Benefícios e recompensas */}
      <section className="secao secao-escura" id="beneficios">
        <div className="container">
          <div className="secao-cabecalho">
            <span className="sobretitulo">Benefícios e recompensas</span>
            <h2>Sua atitude vale pontos</h2>
            <p>Cada entrega validada e cada participação em campanhas autorizadas gera pontos registrados em um extrato transparente. Os pontos podem ser trocados por selos, certificados, brindes e descontos em estabelecimentos parceiros.</p>
          </div>
          {recompensas.carregando ? <Carregando /> : (
            <div className="grade grade-4">
              {(recompensas.dados ?? []).slice(0, 4).map((r) => (
                <div key={r.id} className="cartao" style={{ background: 'rgba(255,255,255,0.06)', borderColor: 'rgba(255,255,255,0.15)', color: '#e9f3ec', boxShadow: 'none' }}>
                  <span className="selo" style={{ background: 'var(--mostarda)', color: 'var(--verde-950)' }}>{numero(r.custoPontos)} pontos</span>
                  <h3 style={{ marginTop: 10 }}>{r.nome}</h3>
                  <p style={{ fontSize: '0.9rem', marginBottom: 0 }}>{rotulo(r.tipo)}{!r.disponivel && ' · indisponível'}</p>
                </div>
              ))}
            </div>
          )}
          <p style={{ marginTop: 22, fontSize: '0.88rem', color: '#bcd6c5' }}>Benefícios municipais, como eventuais incentivos fiscais, dependem de legislação e regulamentação próprias da Prefeitura e não são concedidos automaticamente pela plataforma.</p>
          <Link to="/recompensas" className="botao botao-destaque">Ver regras de pontuação</Link>
        </div>
      </section>

      {/* 7. Mapa e pontos de entrega */}
      <section className="secao secao-clara" id="mapa">
        <div className="container">
          <div className="linha-entre" style={{ alignItems: 'flex-end', marginBottom: 20 }}>
            <div className="secao-cabecalho" style={{ marginBottom: 0 }}>
              <span className="sobretitulo">Pontos de entrega</span>
              <h2>Encontre o ponto mais próximo</h2>
              <p className="texto-suave">Consulte endereços, horários, materiais aceitos e a situação de funcionamento de cada local. Não é preciso ter cadastro.</p>
            </div>
            <Link to="/mapa" className="botao botao-secundario">Abrir mapa completo</Link>
          </div>
          <div className="grade grade-4" style={{ marginBottom: 20 }}>
            <div className="cartao cartao-metrica"><div className="valor">{numero(indicadores.dados?.pontos_ativos)}</div><div className="rotulo">pontos de entrega ativos</div></div>
            <div className="cartao cartao-metrica"><div className="valor">{numero(indicadores.dados?.materiais)}</div><div className="rotulo">tipos de materiais cadastrados</div></div>
            <div className="cartao cartao-metrica"><div className="valor">{numero(indicadores.dados?.bairros_com_coleta)}</div><div className="rotulo">bairros com rota de coleta</div></div>
            <div className="cartao cartao-metrica"><div className="valor">{numero(indicadores.dados?.entregas_aprovadas)}</div><div className="rotulo">entregas validadas</div></div>
          </div>
          {pontos.carregando ? <Carregando /> : <MapaPontos pontos={pontos.dados ?? []} />}
          {ativos.some((p) => p.dadoDemonstracao) && <p className="texto-suave" style={{ fontSize: '0.85rem', marginTop: 8 }}>Pontos marcados como "Demonstração" são fictícios e serão substituídos pelos locais oficiais cadastrados pela Prefeitura.</p>}
        </div>
      </section>

      {/* Patrimônio + sustentabilidade */}
      <section className="secao" id="vassouras">
        <div className="container">
          <div className="secao-cabecalho">
            <span className="sobretitulo">Patrimônio e natureza</span>
            <h2>Preservar Vassouras é cuidar da história e do meio ambiente</h2>
            <p className="texto-suave">Conhecida como a Cidade dos Barões, Vassouras guarda um conjunto histórico ligado ao ciclo do café no Vale do Paraíba, com casarões, igrejas, fazendas e áreas verdes. Manter as ruas limpas e destinar corretamente os resíduos protege esse patrimônio e as nascentes da região.</p>
          </div>
          <div className="grade grade-4">
            {[
              { img: '/images/igreja-matriz.jpg', t: 'Igreja Matriz', d: 'Igreja Matriz de Nossa Senhora da Conceição, marco do centro histórico.', c: 'Halley Pacheco de Oliveira, CC BY-SA 3.0' },
              { img: '/images/casa-da-hera.jpg', t: 'Museu Casa da Hera', d: 'Casa-museu cercada de jardins e bambuzais, testemunho do século XIX.', c: 'Ministério da Cultura, CC BY 2.0' },
              { img: '/images/estacao-ferroviaria.jpg', t: 'Estação ferroviária', d: 'A antiga estação lembra a ferrovia que ligou Vassouras ao escoamento do café.', c: 'Filipo Tardim, CC BY-SA 4.0' },
              { img: '/images/fazenda-cafe.jpg', t: 'Fazendas do café', d: 'Fazendas históricas e paisagens rurais que pedem conservação do solo e da água.', c: 'Angélica C. M. Feijó, CC BY-SA 4.0' },
            ].map((x) => (
              <article key={x.t} className="cartao cartao-imagem">
                <img src={x.img} alt={x.t} loading="lazy" />
                <div className="corpo">
                  <h3>{x.t}</h3>
                  <p className="texto-suave" style={{ margin: 0 }}>{x.d}</p>
                  <small className="texto-suave" style={{ fontSize: '0.7rem', marginTop: 'auto' }}>Foto: {x.c}</small>
                </div>
              </article>
            ))}
          </div>
        </div>
      </section>

      {/* 8. Educação ambiental */}
      <section className="secao secao-verde" id="educacao">
        <div className="container">
          <div className="secao-cabecalho">
            <span className="sobretitulo">Educação ambiental</span>
            <h2>Guia rápido de descarte correto</h2>
            <p className="texto-suave">Orientações para os principais materiais. Clique para ver os pontos que recebem cada um.</p>
          </div>
          {materiais.carregando ? <Carregando /> : (
            <div className="grade grade-3">
              {(materiais.dados ?? []).slice(0, 9).map((m) => (
                <article key={m.id} className="cartao">
                  <span className="selo">{rotulo(m.categoria)}</span>
                  <h3 style={{ marginTop: 10 }}>{m.nome}</h3>
                  <p className="texto-suave" style={{ fontSize: '0.92rem' }}>{m.orientacoesDescarte}</p>
                  <Link to={`/onde-descartar?materialId=${m.id}`}>Onde descartar {m.nome.toLowerCase()}</Link>
                </article>
              ))}
            </div>
          )}
        </div>
      </section>

      {/* 9. Notícias e campanhas */}
      <section className="secao secao-clara" id="noticias">
        <div className="container">
          <div className="linha-entre" style={{ alignItems: 'flex-end', marginBottom: 22 }}>
            <div className="secao-cabecalho" style={{ marginBottom: 0 }}>
              <span className="sobretitulo">Notícias, campanhas e iniciativas</span>
              <h2>Acontece em Vassouras</h2>
            </div>
            <Link to="/noticias" className="botao botao-secundario">Todas as notícias</Link>
          </div>
          {(campanhas.dados ?? []).filter((c) => c.destaqueHome).slice(0, 1).map((c) => (
            <article key={c.id} className="cartao faixa-foto" style={{ marginBottom: 24, padding: 0, overflow: 'hidden', gap: 0 }}>
              <img src={c.imagemUrl || '/images/bambuzal-casa-da-hera.jpg'} alt="" style={{ height: '100%', minHeight: 260, objectFit: 'cover', width: '100%' }} />
              <div style={{ padding: 28 }}>
                <span className="selo selo-azul">Campanha</span> <SeloDemo mostrar={c.dadoDemonstracao} />
                <h3 style={{ fontSize: '1.4rem', marginTop: 10 }}>{c.titulo}</h3>
                <p className="texto-suave">{c.resumo}</p>
                <p><strong>{data(c.dataInicio)} a {data(c.dataFim)}</strong>{c.pontosParticipacao > 0 && <> · {c.pontosParticipacao} pontos por participação</>}</p>
                <Link to={`/campanhas/${c.slug}`} className="botao">Saiba mais e participe</Link>
              </div>
            </article>
          ))}
          {noticias.carregando ? <Carregando /> : (
            <div className="grade grade-3">
              {(noticias.dados?.conteudo ?? []).map((n) => (
                <article key={n.id} className="cartao cartao-imagem">
                  <img src={n.imagemUrl || '/images/praca-barao-2.jpg'} alt="" loading="lazy" />
                  <div className="corpo">
                    <div className="linha"><span className="selo">{rotulo(n.categoria)}</span><SeloDemo mostrar={n.dadoDemonstracao} /></div>
                    <h3><Link to={`/noticias/${n.slug}`} style={{ textDecoration: 'none', color: 'inherit' }}>{n.titulo}</Link></h3>
                    <p className="texto-suave" style={{ margin: 0, fontSize: '0.92rem' }}>{n.resumo}</p>
                    <small className="texto-suave" style={{ marginTop: 'auto' }}>{data(n.publicadoEm)}</small>
                  </div>
                </article>
              ))}
            </div>
          )}
        </div>
      </section>

      {/* 10. Participação cidadã */}
      <section className="secao" id="participacao">
        <div className="container faixa-foto">
          <figure>
            <img src="/images/bambuzal-casa-da-hera.jpg" alt="Bambuzal nos jardins do Museu Casa da Hera" loading="lazy" />
            <figcaption>Bambuzal do Museu Casa da Hera. Foto: Filipo Tardim / Wikimedia Commons (CC BY-SA 4.0)</figcaption>
          </figure>
          <div>
            <span className="sobretitulo">Participação cidadã</span>
            <h2>Você é parte da solução</h2>
            <p className="texto-suave">Viu lixo descartado em local inadequado? Um ponto de coleta está cheio ou danificado? Tem uma ideia para melhorar a coleta no seu bairro? Registre uma solicitação e acompanhe o andamento pelo número de protocolo.</p>
            <ul className="lista-icones" style={{ margin: '18px 0 24px' }}>
              <li>Informar ponto de descarte irregular, com foto e localização</li>
              <li>Comunicar problemas em pontos de coleta</li>
              <li>Solicitar recolhimento, quando o serviço estiver disponível</li>
              <li>Sugerir novos pontos de entrega e enviar sugestões</li>
            </ul>
            <div className="linha">
              <Link to="/minha-conta/solicitacoes/nova" className="botao">Abrir solicitação</Link>
              <Link to="/campanhas" className="botao botao-secundario">Ver campanhas</Link>
            </div>
          </div>
        </div>
      </section>
    </>
  );
}
