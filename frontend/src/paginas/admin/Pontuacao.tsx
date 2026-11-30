import { useState, type FormEvent } from 'react';
import { api } from '../../api/cliente';
import type { Material, Movimentacao, Pagina, Recompensa, Regra, Resgate } from '../../api/tipos';
import { useApi } from '../../hooks/useApi';
import { useAuth } from '../../auth/AuthContext';
import { Alerta, Carregando, Confirmar, Paginacao, SeloDemo, Status, Vazio } from '../../componentes/Ui';
import { useToast } from '../../componentes/Toast';
import { data, dataHora, numero, rotulo } from '../../utilitarios/formato';
import { Crud, opcoesEnum } from './Crud';

interface Parceiro { id: number; nome: string; cnpj?: string; contato?: string; telefone?: string; email?: string; endereco?: string; ativo: boolean; dadoDemonstracao: boolean }

export default function Pontuacao() {
  const { temPerfil } = useAuth();
  const gestor = temPerfil('ADMIN', 'GESTOR_AMBIENTAL');
  const abas = gestor ? ['Resgates', 'Regras de pontuação', 'Recompensas', 'Parceiros', 'Crédito de atividade', 'Extrato de cidadão'] : ['Resgates', 'Extrato de cidadão'];
  const [aba, setAba] = useState(abas[0]);
  const materiais = useApi<Pagina<Material>>(gestor ? '/api/admin/materiais' : null, { tamanho: 200 });
  const parceiros = useApi<Parceiro[]>(gestor ? '/api/admin/pontuacao/parceiros' : null);
  return (
    <>
      <div className="abas" role="tablist">{abas.map((a) => <button key={a} role="tab" aria-selected={aba === a} className={aba === a ? 'ativo' : ''} onClick={() => { setAba(a); void parceiros.recarregar(); }}>{a}</button>)}</div>
      {aba === 'Resgates' && <Resgates />}
      {aba === 'Regras de pontuação' && (
        <Crud<Regra> titulo="Regras de pontuação" descricao="Pontos por unidade, limites por período, validade e vigência. Alterações não afetam lançamentos já realizados." endpoint="/api/admin/pontuacao/regras" filtroTexto={false}
          colunas={[{ titulo: 'Código', valor: (r) => r.codigo }, { titulo: 'Nome', valor: (r) => r.nome }, { titulo: 'Atividade', valor: (r) => rotulo(r.tipoAtividade) },
            { titulo: 'Material', valor: (r) => r.material ?? '—' }, { titulo: 'Pontos/un.', valor: (r) => numero(r.pontosPorUnidade, 2) },
            { titulo: 'Limite', valor: (r) => r.limitePontosPeriodo ? `${r.limitePontosPeriodo} / ${r.periodoLimiteDias} dias` : '—' },
            { titulo: 'Validade', valor: (r) => r.validadeDias ? `${r.validadeDias} dias` : '—' }, { titulo: 'Situação', valor: (r) => <Status valor={r.ativa ? 'ATIVA' : 'INATIVO'} /> }]}
          campos={[{ nome: 'codigo', rotulo: 'Código', obrigatorio: true }, { nome: 'nome', rotulo: 'Nome', obrigatorio: true },
            { nome: 'tipoAtividade', rotulo: 'Tipo de atividade', tipo: 'select', obrigatorio: true, opcoes: opcoesEnum(['ENTREGA_MATERIAL', 'CAMPANHA', 'OUTRA'], rotulo) },
            { nome: 'materialId', rotulo: 'Material (para entregas)', tipo: 'select', opcoes: (materiais.dados?.conteudo ?? []).map((m) => ({ valor: m.id, rotulo: m.nome })) },
            { nome: 'pontosPorUnidade', rotulo: 'Pontos por unidade', tipo: 'numero', passo: '0.01', obrigatorio: true },
            { nome: 'limitePontosPeriodo', rotulo: 'Limite de pontos no período', tipo: 'numero' }, { nome: 'periodoLimiteDias', rotulo: 'Período do limite (dias)', tipo: 'numero' },
            { nome: 'validadeDias', rotulo: 'Validade dos pontos (dias)', tipo: 'numero' }, { nome: 'vigenciaInicio', rotulo: 'Vigência - início', tipo: 'data' },
            { nome: 'vigenciaFim', rotulo: 'Vigência - fim', tipo: 'data' }, { nome: 'ativa', rotulo: 'Ativa', tipo: 'check' }]}
          inicial={{ tipoAtividade: 'ENTREGA_MATERIAL', ativa: true }} paraForm={(r) => ({ ...r })} />
      )}
      {aba === 'Recompensas' && (
        <Crud<Recompensa> titulo="Recompensas" descricao="Benefícios municipais só ficam disponíveis quando a referência à norma que os regulamenta é informada." endpoint="/api/admin/pontuacao/recompensas" filtroTexto={false}
          colunas={[{ titulo: 'Nome', valor: (r) => <>{r.nome} <SeloDemo mostrar={r.dadoDemonstracao} /></> }, { titulo: 'Tipo', valor: (r) => rotulo(r.tipo) }, { titulo: 'Custo', valor: (r) => numero(r.custoPontos) },
            { titulo: 'Estoque', valor: (r) => r.estoque ?? 'Ilimitado' }, { titulo: 'Parceiro', valor: (r) => r.parceiro?.nome ?? '—' },
            { titulo: 'Disponível', valor: (r) => <Status valor={r.disponivel ? 'ATIVO' : 'INATIVO'} /> }]}
          campos={[{ nome: 'nome', rotulo: 'Nome', obrigatorio: true }, { nome: 'tipo', rotulo: 'Tipo', tipo: 'select', obrigatorio: true, opcoes: opcoesEnum(['SELO', 'CERTIFICADO', 'BRINDE', 'DESCONTO_PARCEIRO', 'BENEFICIO_MUNICIPAL'], rotulo) },
            { nome: 'custoPontos', rotulo: 'Custo em pontos', tipo: 'numero', obrigatorio: true }, { nome: 'estoque', rotulo: 'Estoque (vazio = ilimitado)', tipo: 'numero' },
            { nome: 'limitePorUsuario', rotulo: 'Limite por cidadão', tipo: 'numero' }, { nome: 'parceiroId', rotulo: 'Parceiro', tipo: 'select', opcoes: (parceiros.dados ?? []).map((p) => ({ valor: p.id, rotulo: p.nome })) },
            { nome: 'regulamentacaoRef', rotulo: 'Norma que regulamenta (obrigatório para benefício municipal)', cheio: true, ajuda: 'Ex.: Lei Municipal nº ..., Decreto nº ...' },
            { nome: 'imagemUrl', rotulo: 'Imagem (caminho /images/... ou URL https)', cheio: true }, { nome: 'descricao', rotulo: 'Descrição', tipo: 'textarea' }, { nome: 'ativa', rotulo: 'Ativa', tipo: 'check' }]}
          inicial={{ tipo: 'SELO', ativa: true }} paraForm={(r) => ({ ...r, parceiroId: r.parceiro?.id })} />
      )}
      {aba === 'Parceiros' && (
        <Crud<Parceiro> titulo="Parceiros" endpoint="/api/admin/pontuacao/parceiros" filtroTexto={false}
          colunas={[{ titulo: 'Nome', valor: (p) => <>{p.nome} <SeloDemo mostrar={p.dadoDemonstracao} /></> }, { titulo: 'CNPJ', valor: (p) => p.cnpj ?? '—' }, { titulo: 'Contato', valor: (p) => p.contato ?? '—' },
            { titulo: 'Situação', valor: (p) => <Status valor={p.ativo ? 'ATIVO' : 'INATIVO'} /> }]}
          campos={[{ nome: 'nome', rotulo: 'Nome', obrigatorio: true, cheio: true }, { nome: 'cnpj', rotulo: 'CNPJ' }, { nome: 'contato', rotulo: 'Contato' }, { nome: 'telefone', rotulo: 'Telefone' },
            { nome: 'email', rotulo: 'E-mail', tipo: 'email' }, { nome: 'endereco', rotulo: 'Endereço', cheio: true }, { nome: 'ativo', rotulo: 'Ativo', tipo: 'check' }]}
          inicial={{ ativo: true }} paraForm={(p) => ({ ...p })} />
      )}
      {aba === 'Crédito de atividade' && <CreditoAtividade />}
      {aba === 'Extrato de cidadão' && <ExtratoCidadao podeEstornar={gestor} />}
    </>
  );
}

function Resgates() {
  const toast = useToast();
  const [f, setF] = useState({ status: 'SOLICITADO', texto: '', pagina: 0 });
  const { dados, carregando, erro, recarregar } = useApi<Pagina<Resgate>>('/api/admin/pontuacao/resgates', f);
  const [cancelar, setCancelar] = useState<Resgate | null>(null);
  const [just, setJust] = useState('');
  const acao = async (r: Resgate, a: 'aprovar' | 'entregar') => {
    try { await api(`/api/admin/pontuacao/resgates/${r.id}/${a}`, { metodo: 'POST' }); toast(a === 'aprovar' ? 'Resgate aprovado.' : 'Entrega registrada.'); void recarregar(); } catch (e) { toast((e as Error).message, true); }
  };
  return (
    <>
      <h1>Resgates</h1>
      <div className="filtros">
        <div className="campo"><label htmlFor="r-s">Situação</label><select id="r-s" value={f.status} onChange={(e) => setF({ ...f, status: e.target.value, pagina: 0 })}><option value="">Todas</option>{['SOLICITADO', 'APROVADO', 'ENTREGUE', 'CANCELADO'].map((s) => <option key={s} value={s}>{rotulo(s)}</option>)}</select></div>
        <div className="campo"><label htmlFor="r-t">Busca</label><input id="r-t" value={f.texto} onChange={(e) => setF({ ...f, texto: e.target.value, pagina: 0 })} placeholder="Código, cidadão ou recompensa" /></div>
      </div>
      {erro && <Alerta tipo="erro">{erro}</Alerta>}
      {carregando && !dados ? <Carregando /> : !dados?.conteudo.length ? <Vazio>Nenhum resgate.</Vazio> : (
        <div className="tabela-wrap"><table className="tabela"><thead><tr><th>Código</th><th>Data</th><th>Cidadão</th><th>Recompensa</th><th>Pontos</th><th>Situação</th><th></th></tr></thead>
          <tbody>{dados.conteudo.map((r) => (
            <tr key={r.id}><td>{r.codigo}</td><td>{dataHora(r.criadoEm)}</td><td>{r.usuarioNome}</td><td>{r.recompensa}</td><td>{numero(r.custoPontos)}</td>
              <td><Status valor={r.status} />{r.justificativa && <div className="texto-suave" style={{ fontSize: '0.8rem' }}>{r.justificativa}</div>}</td>
              <td className="acoes"><span className="linha" style={{ justifyContent: 'flex-end', gap: 6 }}>
                {r.status === 'SOLICITADO' && <button className="botao botao-pequeno" onClick={() => acao(r, 'aprovar')}>Aprovar</button>}
                {r.status === 'APROVADO' && <button className="botao botao-pequeno" onClick={() => acao(r, 'entregar')}>Marcar entregue</button>}
                {(r.status === 'SOLICITADO' || r.status === 'APROVADO') && <button className="botao botao-secundario botao-pequeno" onClick={() => { setCancelar(r); setJust(''); }}>Cancelar</button>}
              </span></td></tr>
          ))}</tbody></table></div>
      )}
      {dados && <Paginacao pagina={dados.pagina} totalPaginas={dados.totalPaginas} aoMudar={(p) => setF({ ...f, pagina: p })} />}
      <Confirmar aberto={!!cancelar} titulo="Cancelar resgate" perigo aoCancelar={() => setCancelar(null)}
        mensagem={<p>Os {numero(cancelar?.custoPontos)} pontos serão devolvidos ao cidadão por meio de um lançamento de estorno.</p>}
        aoConfirmar={async () => {
          if (just.trim().length < 5) return toast('Informe a justificativa (mínimo 5 caracteres).', true);
          try { await api(`/api/admin/pontuacao/resgates/${cancelar!.id}/cancelar`, { metodo: 'POST', corpo: { justificativa: just } }); toast('Resgate cancelado.'); setCancelar(null); void recarregar(); } catch (e) { toast((e as Error).message, true); }
        }}>
        <div className="campo" style={{ marginTop: 12 }}><label htmlFor="r-just">Justificativa *</label><textarea id="r-just" value={just} onChange={(e) => setJust(e.target.value)} /></div>
      </Confirmar>
    </>
  );
}

function CreditoAtividade() {
  const toast = useToast();
  const regras = useApi<Regra[]>('/api/admin/pontuacao/regras');
  const [f, setF] = useState({ usuarioId: '', regraId: '', quantidade: '1', descricao: '' });
  const [erro, setErro] = useState<string | null>(null);
  const enviar = async (e: FormEvent) => {
    e.preventDefault();
    setErro(null);
    try {
      await api('/api/admin/pontuacao/atividades', { metodo: 'POST', corpo: { usuarioId: Number(f.usuarioId), regraId: Number(f.regraId), quantidade: Number(f.quantidade), descricao: f.descricao } });
      toast('Pontos creditados.');
      setF({ usuarioId: '', regraId: '', quantidade: '1', descricao: '' });
    } catch (e) { setErro((e as Error).message); }
  };
  return (
    <form className="cartao" style={{ maxWidth: 640 }} onSubmit={enviar}>
      <h1 style={{ fontSize: '1.4rem' }}>Crédito por outra atividade</h1>
      <p className="texto-suave">Use para atividades definidas pela Prefeitura (ex.: oficinas). O crédito segue a regra selecionada e fica registrado no extrato e na auditoria.</p>
      {erro && <Alerta tipo="erro">{erro}</Alerta>}
      <div className="form-grade">
        <div className="campo"><label htmlFor="ca-u">ID do cidadão *</label><input id="ca-u" type="number" value={f.usuarioId} onChange={(e) => setF({ ...f, usuarioId: e.target.value })} required /><span className="ajuda">Consulte o ID na tela Cidadãos.</span></div>
        <div className="campo"><label htmlFor="ca-r">Regra *</label><select id="ca-r" value={f.regraId} onChange={(e) => setF({ ...f, regraId: e.target.value })} required><option value="">Selecione</option>{(regras.dados ?? []).filter((r) => r.tipoAtividade === 'OUTRA' && r.ativa).map((r) => <option key={r.id} value={r.id}>{r.nome} ({numero(r.pontosPorUnidade)} pts)</option>)}</select></div>
        <div className="campo"><label htmlFor="ca-q">Quantidade *</label><input id="ca-q" type="number" step="any" value={f.quantidade} onChange={(e) => setF({ ...f, quantidade: e.target.value })} required /></div>
      </div>
      <div className="campo"><label htmlFor="ca-d">Descrição *</label><input id="ca-d" value={f.descricao} onChange={(e) => setF({ ...f, descricao: e.target.value })} required /></div>
      <button className="botao" type="submit" disabled={!f.usuarioId || !f.regraId || !f.descricao}>Creditar</button>
    </form>
  );
}

function ExtratoCidadao({ podeEstornar }: { podeEstornar: boolean }) {
  const toast = useToast();
  const [id, setId] = useState('');
  const [busca, setBusca] = useState<string | null>(null);
  const [pagina, setPagina] = useState(0);
  const { dados, carregando, erro, recarregar } = useApi<Pagina<Movimentacao>>(busca ? `/api/admin/pontuacao/extrato/${busca}` : null, { pagina });
  const [estornar, setEstornar] = useState<Movimentacao | null>(null);
  const [motivo, setMotivo] = useState('');
  return (
    <>
      <h1>Extrato de cidadão</h1>
      <form className="filtros" onSubmit={(e) => { e.preventDefault(); setPagina(0); setBusca(id); }}>
        <div className="campo"><label htmlFor="ex-id">ID do cidadão</label><input id="ex-id" type="number" value={id} onChange={(e) => setId(e.target.value)} /></div>
        <button className="botao" type="submit" disabled={!id}>Consultar</button>
      </form>
      {erro && <Alerta tipo="erro">{erro}</Alerta>}
      {busca && (carregando ? <Carregando /> : !dados?.conteudo.length ? <Vazio>Sem lançamentos.</Vazio> : (
        <>
          <div className="tabela-wrap"><table className="tabela"><thead><tr><th>#</th><th>Data</th><th>Tipo</th><th>Origem</th><th>Descrição</th><th>Validade</th><th>Pontos</th><th></th></tr></thead>
            <tbody>{dados.conteudo.map((m) => (
              <tr key={m.id}><td>{m.id}</td><td>{dataHora(m.criadoEm)}</td><td><Status valor={m.tipo} /></td><td>{rotulo(m.origemTipo)}{m.referenciaId ? ` (ref. #${m.referenciaId})` : ''}</td><td>{m.descricao}</td><td>{m.expiraEm ? data(m.expiraEm) : '—'}</td>
                <td style={{ fontWeight: 700, color: m.pontos > 0 ? 'var(--verde-700)' : 'var(--perigo)' }}>{m.pontos > 0 ? '+' : ''}{m.pontos}</td>
                <td className="acoes">{podeEstornar && m.tipo === 'CREDITO' && m.origemTipo !== 'ENTREGA' && <button className="botao botao-secundario botao-pequeno" onClick={() => { setEstornar(m); setMotivo(''); }}>Estornar</button>}</td></tr>
            ))}</tbody></table></div>
          <Paginacao pagina={dados.pagina} totalPaginas={dados.totalPaginas} aoMudar={setPagina} />
        </>
      ))}
      <Confirmar aberto={!!estornar} titulo="Estornar lançamento" perigo aoCancelar={() => setEstornar(null)}
        mensagem={<p>Será criado um lançamento compensatório de {estornar ? -estornar.pontos : 0} pontos. O lançamento original permanece no histórico.</p>}
        aoConfirmar={async () => {
          try { await api('/api/admin/pontuacao/estornos', { metodo: 'POST', corpo: { movimentacaoId: estornar!.id, motivo } }); toast('Estorno registrado.'); setEstornar(null); void recarregar(); } catch (e) { toast((e as Error).message, true); }
        }}>
        <div className="campo" style={{ marginTop: 12 }}><label htmlFor="es-m">Motivo *</label><input id="es-m" value={motivo} onChange={(e) => setMotivo(e.target.value)} /></div>
      </Confirmar>
    </>
  );
}
