import { Link, useParams } from 'react-router-dom';
import { useApi } from '../../hooks/useApi';
import type { PontoPublico } from '../../api/tipos';
import { MapaPontos } from '../../componentes/MapaPontos';
import { Alerta, CabecalhoPagina, Carregando, SeloDemo, Status } from '../../componentes/Ui';
import { rotulo } from '../../utilitarios/formato';

export default function PontoDetalhe() {
  const { id } = useParams();
  const { dados: p, carregando, erro } = useApi<PontoPublico>(`/api/publico/pontos/${id}`);
  if (carregando) return <div className="container conteudo-pagina"><Carregando /></div>;
  if (erro || !p) return <div className="container conteudo-pagina"><Alerta tipo="erro">{erro ?? 'Ponto não encontrado.'}</Alerta></div>;
  const rota = `https://www.openstreetmap.org/directions?to=${p.latitude},${p.longitude}`;
  return (
    <>
      <CabecalhoPagina titulo={p.nome} descricao={`${p.endereco} — ${p.bairro.nome}`} />
      <div className="container conteudo-pagina layout-lateral" style={{ gridTemplateColumns: '1fr 1.2fr' }}>
        <div className="cartao">
          <div className="linha" style={{ marginBottom: 12 }}><Status valor={p.status} /><span className="selo selo-neutro">{rotulo(p.tipo)}</span><SeloDemo mostrar={p.dadoDemonstracao} /></div>
          {p.descricao && <p>{p.descricao}</p>}
          <dl className="detalhes-grade">
            <dt>Endereço</dt><dd>{p.endereco}</dd>
            <dt>Bairro</dt><dd>{p.bairro.nome}</dd>
            <dt>Horário</dt><dd>{p.horarioFuncionamento ?? 'Não informado'}</dd>
            {p.telefone && <><dt>Telefone</dt><dd>{p.telefone}</dd></>}
            <dt>Registro de entregas</dt><dd>{p.aceitaRegistro ? 'Disponível por QR Code' : 'Indisponível'}</dd>
          </dl>
          <h3 style={{ marginTop: 18 }}>Materiais aceitos</h3>
          <ul className="lista-icones">
            {p.materiais.map((m) => <li key={m.id}><Link to={`/onde-descartar?materialId=${m.id}`}>{m.nome}</Link></li>)}
          </ul>
          <p className="texto-suave" style={{ fontSize: '0.85rem', marginTop: 14 }}>Este ponto recebe somente os materiais listados acima.</p>
          <div className="linha" style={{ marginTop: 16 }}>
            <a className="botao botao-secundario" href={rota} target="_blank" rel="noopener noreferrer">Como chegar</a>
            {p.aceitaRegistro && <Link className="botao" to="/registrar-entrega">Registrar entrega</Link>}
            <Link className="botao-link" to={`/minha-conta/solicitacoes/nova?pontoId=${p.id}&tipo=PROBLEMA_PONTO`}>Informar problema neste ponto</Link>
          </div>
        </div>
        <MapaPontos pontos={[p]} />
      </div>
    </>
  );
}
