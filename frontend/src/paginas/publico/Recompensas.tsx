import { Link } from 'react-router-dom';
import { useApi } from '../../hooks/useApi';
import type { Recompensa, Regra } from '../../api/tipos';
import { CabecalhoPagina, Carregando, SeloDemo, Vazio } from '../../componentes/Ui';
import { numero, rotulo } from '../../utilitarios/formato';

export default function RecompensasPublica() {
  const regras = useApi<Regra[]>('/api/publico/regras-pontuacao');
  const recompensas = useApi<Recompensa[]>('/api/publico/recompensas');
  return (
    <>
      <CabecalhoPagina titulo="Pontos e recompensas" descricao="Entenda como acumular pontos com entregas validadas e campanhas, e conheça as recompensas disponíveis." foto="/images/laguinho-praca.jpg" />
      <div className="container conteudo-pagina">
        <section className="grade grade-3" style={{ marginBottom: 32 }}>
          <div className="cartao"><h3>Pontos só após validação</h3><p className="texto-suave">O registro pelo QR Code cria uma solicitação. Os pontos entram no extrato somente depois da conferência por um funcionário ou da pesagem.</p></div>
          <div className="cartao"><h3>Extrato transparente</h3><p className="texto-suave">Todos os créditos, débitos e estornos ficam registrados. Nenhum saldo é alterado sem um lançamento correspondente.</p></div>
          <div className="cartao"><h3>Limites e validade</h3><p className="texto-suave">Cada atividade possui limite de pontos por período e prazo de validade definidos pela Prefeitura.</p></div>
        </section>

        <h2>Regras de pontuação vigentes</h2>
        {regras.carregando ? <Carregando /> : (regras.dados ?? []).length === 0 ? <Vazio>Nenhuma regra vigente.</Vazio> : (
          <div className="tabela-wrap" style={{ marginBottom: 36 }}>
            <table className="tabela">
              <thead><tr><th>Atividade</th><th>Material</th><th>Pontos</th><th>Limite</th><th>Validade</th></tr></thead>
              <tbody>
                {regras.dados!.map((r) => (
                  <tr key={r.id}>
                    <td>{r.nome}<div className="texto-suave" style={{ fontSize: '0.8rem' }}>{rotulo(r.tipoAtividade)}</div></td>
                    <td>{r.material ?? '—'}</td>
                    <td>{numero(r.pontosPorUnidade, 2)} {r.unidade ? `por ${rotulo(r.unidade)}` : 'por atividade'}</td>
                    <td>{r.limitePontosPeriodo ? `${numero(r.limitePontosPeriodo)} pts a cada ${r.periodoLimiteDias} dias` : 'Sem limite'}</td>
                    <td>{r.validadeDias ? `${r.validadeDias} dias` : 'Não expira'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        <h2>Recompensas</h2>
        {recompensas.carregando ? <Carregando /> : (
          <div className="grade grade-3">
            {(recompensas.dados ?? []).map((r) => (
              <article key={r.id} className="cartao">
                <div className="linha-entre"><span className="selo">{rotulo(r.tipo)}</span><SeloDemo mostrar={r.dadoDemonstracao} /></div>
                <h3 style={{ marginTop: 10 }}>{r.nome}</h3>
                <p className="texto-suave">{r.descricao}</p>
                <p><strong>{numero(r.custoPontos)} pontos</strong>{r.estoque != null && ` · ${r.estoque} disponíveis`}</p>
                {r.parceiro && <p className="texto-suave" style={{ fontSize: '0.9rem' }}>Parceiro: {r.parceiro.nome}</p>}
                {!r.disponivel && <p className="selo selo-alerta">{r.requerRegulamentacao ? 'Depende de regulamentação municipal' : 'Indisponível no momento'}</p>}
              </article>
            ))}
          </div>
        )}
        <div className="linha" style={{ marginTop: 28 }}>
          <Link to="/minha-conta/recompensas" className="botao">Resgatar com meus pontos</Link>
          <Link to="/cadastro" className="botao botao-secundario">Criar conta</Link>
        </div>
      </div>
    </>
  );
}
