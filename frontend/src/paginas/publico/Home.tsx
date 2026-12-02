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

      {/* 4. Como funciona */}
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

      {/* 5. Benefícios e recompensas */}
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


      {/* 6. Participação cidadã */}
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

        {/* 7. CTA*/}
      <section className="secao secao-verde" id="convite">
        <div className="container linha" style={{ justifyContent: 'space-between', flexWrap: 'wrap', gap: 24 }}>
          <div style={{ maxWidth: 640 }}>
            <span className="sobretitulo">Prefeitura e cidadão</span>
            <h2>Aqui você também acompanha o que a Prefeitura está fazendo</h2>
            <p className="texto-suave">
              Além de saber onde e quando descartar, você vê as campanhas em andamento,
              lê os comunicados da Prefeitura e acompanha pelo protocolo o que foi feito
              com as solicitações que enviar.
            </p>
            <p className="texto-suave" style={{ fontSize: '0.9rem' }}>
              Consultar é livre. A conta serve para participar das campanhas e acompanhar suas solicitações.
            </p>
          </div>
          <div className="linha">
            <Link to="/noticias" className="botao">Ver notícias e campanhas</Link>
            <Link to="/cadastro" className="botao botao-secundario">Criar conta</Link>
          </div>
        </div>
      </section>
    </>
  );
}
