import { useEffect, useState, type FormEvent } from 'react';
import { Link, NavLink, Route, Routes, useNavigate, useSearchParams } from 'react-router-dom';
import { api, baixar } from '../../api/cliente';
import { useApi } from '../../hooks/useApi';
import type { Bairro, Entrega, MeusDados, Movimentacao, Notificacao, Pagina, Participacao, PontoPublico, Recompensa, Resgate, ResumoCidadao, Solicitacao } from '../../api/tipos';
import { useAuth } from '../../auth/AuthContext';
import { Alerta, CabecalhoPagina, Carregando, Confirmar, Paginacao, Status, Vazio } from '../../componentes/Ui';
import { useToast } from '../../componentes/Toast';
import { data, dataHora, mascararTelefone, numero, rotulo, senhaForte } from '../../utilitarios/formato';

export default function MinhaConta() {
  const { usuario } = useAuth();
  const resumo = useApi<ResumoCidadao>('/api/me/resumo');
  return (
    <>
      <CabecalhoPagina titulo={`Olá, ${usuario?.nome.split(' ')[0] ?? ''}!`} descricao="Acompanhe seus pontos, entregas, recompensas e solicitações.">
        <div className="linha" style={{ marginTop: 16 }}>
          <Link to="/registrar-entrega" className="botao botao-destaque">Registrar entrega</Link>
          <Link to="/minha-conta/solicitacoes/nova" className="botao botao-claro">Nova solicitação</Link>
        </div>
      </CabecalhoPagina>
      <div className="container conteudo-pagina">
        <div className="grade grade-4" style={{ marginBottom: 24 }}>
          <div className="cartao cartao-metrica"><div className="valor">{numero(resumo.dados?.saldo)}</div><div className="rotulo">pontos disponíveis</div></div>
          <div className="cartao cartao-metrica"><div className="valor">{numero(resumo.dados?.entregasPendentes)}</div><div className="rotulo">entregas aguardando validação</div></div>
          <div className="cartao cartao-metrica"><div className="valor">{numero(resumo.dados?.entregasAprovadas)}</div><div className="rotulo">entregas aprovadas</div></div>
          <div className="cartao cartao-metrica"><div className="valor">{numero(resumo.dados?.notificacoesNaoLidas)}</div><div className="rotulo">notificações não lidas</div></div>
        </div>
        <nav className="abas" aria-label="Minha conta">
          <NavLink end to="/minha-conta">Extrato</NavLink>
          <NavLink to="/minha-conta/entregas">Entregas</NavLink>
          <NavLink to="/minha-conta/recompensas">Recompensas</NavLink>
          <NavLink to="/minha-conta/campanhas">Campanhas</NavLink>
          <NavLink to="/minha-conta/solicitacoes">Solicitações</NavLink>
          <NavLink to="/minha-conta/notificacoes">Notificações</NavLink>
          <NavLink to="/minha-conta/dados">Meus dados</NavLink>
        </nav>
        <Routes>
          <Route index element={<Extrato />} />
          <Route path="extrato" element={<Extrato />} />
          <Route path="entregas" element={<MinhasEntregas />} />
          <Route path="recompensas" element={<MinhasRecompensas aoMudar={resumo.recarregar} saldo={resumo.dados?.saldo ?? 0} />} />
          <Route path="campanhas" element={<MinhasCampanhas />} />
          <Route path="solicitacoes" element={<MinhasSolicitacoes />} />
          <Route path="solicitacoes/nova" element={<NovaSolicitacao />} />
          <Route path="notificacoes" element={<Notificacoes aoMudar={resumo.recarregar} />} />
          <Route path="dados" element={<MeusDadosForm />} />
        </Routes>
      </div>
    </>
  );
}

function Extrato() {
  const [pagina, setPagina] = useState(0);
  const { dados, carregando, erro } = useApi<Pagina<Movimentacao>>('/api/me/extrato', { pagina });
  if (carregando) return <Carregando />;
  if (erro) return <Alerta tipo="erro">{erro}</Alerta>;
  if (!dados?.conteudo.length) return <Vazio>Você ainda não possui lançamentos. Registre uma entrega para começar a pontuar.</Vazio>;
  return (
    <>
      <h2 style={{ fontSize: '1.25rem' }}>Extrato de pontos</h2>
      <p className="texto-suave">Créditos, débitos e estornos ficam registrados permanentemente. Estornos geram lançamentos compensatórios, sem apagar o histórico original.</p>
      <div className="tabela-wrap">
        <table className="tabela">
          <thead><tr><th>Data</th><th>Tipo</th><th>Descrição</th><th>Validade</th><th style={{ textAlign: 'right' }}>Pontos</th></tr></thead>
          <tbody>
            {dados.conteudo.map((m) => (
              <tr key={m.id}>
                <td>{dataHora(m.criadoEm)}</td>
                <td><Status valor={m.tipo} /></td>
                <td>{m.descricao}</td>
                <td>{m.expiraEm ? data(m.expiraEm) : '—'}</td>
                <td style={{ textAlign: 'right', fontWeight: 700, color: m.pontos > 0 ? 'var(--verde-700)' : 'var(--perigo)' }}>{m.pontos > 0 ? '+' : ''}{numero(m.pontos)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <Paginacao pagina={dados.pagina} totalPaginas={dados.totalPaginas} aoMudar={setPagina} />
    </>
  );
}

function MinhasEntregas() {
  const [pagina, setPagina] = useState(0);
  const { dados, carregando, erro } = useApi<Pagina<Entrega>>('/api/me/entregas', { pagina });
  if (carregando) return <Carregando />;
  if (erro) return <Alerta tipo="erro">{erro}</Alerta>;
  if (!dados?.conteudo.length) return <Vazio>Nenhuma entrega registrada. <Link to="/registrar-entrega">Registrar entrega</Link></Vazio>;
  return (
    <>
      <div className="tabela-wrap">
        <table className="tabela">
          <thead><tr><th>Código</th><th>Data</th><th>Ponto</th><th>Materiais</th><th>Situação</th><th>Pontos</th></tr></thead>
          <tbody>
            {dados.conteudo.map((e) => (
              <tr key={e.id}>
                <td>{e.codigo}</td>
                <td>{dataHora(e.criadoEm)}</td>
                <td>{e.ponto}</td>
                <td>{e.itens.map((i) => `${i.material}: ${numero(i.quantidadeDeclarada, 3)} ${rotulo(i.unidade)}${i.quantidadeValidada != null ? ` (validado ${numero(i.quantidadeValidada, 3)})` : ''}`).join('; ')}</td>
                <td><Status valor={e.status} />{e.justificativa && <div className="texto-suave" style={{ fontSize: '0.82rem', marginTop: 4 }}>Motivo: {e.justificativa}</div>}</td>
                <td>{e.pontosCreditados ? numero(e.pontosCreditados) : '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <Paginacao pagina={dados.pagina} totalPaginas={dados.totalPaginas} aoMudar={setPagina} />
    </>
  );
}

function MinhasRecompensas({ saldo, aoMudar }: { saldo: number; aoMudar: () => void }) {
  const toast = useToast();
  const recompensas = useApi<Recompensa[]>('/api/publico/recompensas');
  const resgates = useApi<Resgate[]>('/api/me/resgates');
  const [confirmar, setConfirmar] = useState<Recompensa | null>(null);
  const [cancelar, setCancelar] = useState<Resgate | null>(null);
  const [ocupado, setOcupado] = useState(false);

  const resgatar = async () => {
    if (!confirmar) return;
    setOcupado(true);
    try {
      await api('/api/me/resgates', { metodo: 'POST', params: { recompensaId: confirmar.id } });
      toast('Resgate solicitado! Aguarde a aprovação.');
      setConfirmar(null);
      void resgates.recarregar(); void recompensas.recarregar(); aoMudar();
    } catch (e) {
      toast((e as Error).message, true);
    } finally {
      setOcupado(false);
    }
  };

  const confirmarCancelamento = async () => {
    if (!cancelar) return;
    setOcupado(true);
    try {
      await api(`/api/me/resgates/${cancelar.id}/cancelar`, { metodo: 'POST' });
      toast('Resgate cancelado e pontos devolvidos.');
      setCancelar(null);
      void resgates.recarregar(); aoMudar();
    } catch (e) {
      toast((e as Error).message, true);
    } finally {
      setOcupado(false);
    }
  };

  return (
    <>
      <h2 style={{ fontSize: '1.25rem' }}>Recompensas disponíveis</h2>
      {recompensas.carregando ? <Carregando /> : (
        <div className="grade grade-3" style={{ marginBottom: 28 }}>
          {(recompensas.dados ?? []).map((r) => (
            <div key={r.id} className="cartao">
              <span className="selo">{rotulo(r.tipo)}</span>
              <h3 style={{ marginTop: 8 }}>{r.nome}</h3>
              <p className="texto-suave" style={{ fontSize: '0.9rem' }}>{r.descricao}</p>
              <p><strong>{numero(r.custoPontos)} pontos</strong></p>
              <button className="botao botao-pequeno" disabled={!r.disponivel || saldo < r.custoPontos} onClick={() => setConfirmar(r)}>
                {!r.disponivel ? 'Indisponível' : saldo < r.custoPontos ? 'Pontos insuficientes' : 'Resgatar'}
              </button>
            </div>
          ))}
        </div>
      )}
      <h2 style={{ fontSize: '1.25rem' }}>Meus resgates</h2>
      {resgates.carregando ? <Carregando /> : !(resgates.dados ?? []).length ? <Vazio>Nenhum resgate realizado.</Vazio> : (
        <div className="tabela-wrap">
          <table className="tabela">
            <thead><tr><th>Código</th><th>Data</th><th>Recompensa</th><th>Pontos</th><th>Situação</th><th></th></tr></thead>
            <tbody>
              {resgates.dados!.map((r) => (
                <tr key={r.id}>
                  <td>{r.codigo}</td><td>{dataHora(r.criadoEm)}</td><td>{r.recompensa}</td><td>{numero(r.custoPontos)}</td>
                  <td><Status valor={r.status} />{r.justificativa && <div className="texto-suave" style={{ fontSize: '0.8rem' }}>{r.justificativa}</div>}</td>
                  <td className="acoes">{r.status === 'SOLICITADO' && <button className="botao botao-secundario botao-pequeno" onClick={() => setCancelar(r)}>Cancelar</button>}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <Confirmar aberto={!!confirmar} titulo="Confirmar resgate" ocupado={ocupado} aoCancelar={() => setConfirmar(null)} aoConfirmar={resgatar}
        mensagem={<p>Resgatar <strong>{confirmar?.nome}</strong> por <strong>{numero(confirmar?.custoPontos)}</strong> pontos? Os pontos serão debitados agora e devolvidos se o resgate for cancelado.</p>} />
      <Confirmar aberto={!!cancelar} titulo="Cancelar resgate" perigo ocupado={ocupado} aoCancelar={() => setCancelar(null)} aoConfirmar={confirmarCancelamento}
        mensagem={<p>Cancelar o resgate <strong>{cancelar?.codigo}</strong>? Os pontos serão devolvidos ao seu saldo.</p>} />
    </>
  );
}

function MinhasCampanhas() {
  const toast = useToast();
  const { dados, carregando, recarregar } = useApi<Participacao[]>('/api/me/campanhas');
  const cancelar = async (id: number) => {
    try { await api(`/api/me/campanhas/participacoes/${id}/cancelar`, { metodo: 'POST' }); toast('Inscrição cancelada.'); void recarregar(); } catch (e) { toast((e as Error).message, true); }
  };
  if (carregando) return <Carregando />;
  if (!dados?.length) return <Vazio>Você não está inscrito em campanhas. <Link to="/campanhas">Ver campanhas</Link></Vazio>;
  return (
    <div className="tabela-wrap">
      <table className="tabela">
        <thead><tr><th>Campanha</th><th>Inscrição</th><th>Situação</th><th></th></tr></thead>
        <tbody>{dados.map((p) => (
          <tr key={p.id}><td>{p.campanha}</td><td>{dataHora(p.criadoEm)}</td><td><Status valor={p.status} /></td>
            <td className="acoes">{p.status === 'INSCRITO' && <button className="botao botao-secundario botao-pequeno" onClick={() => cancelar(p.id)}>Cancelar inscrição</button>}</td></tr>
        ))}</tbody>
      </table>
    </div>
  );
}

function MinhasSolicitacoes() {
  const { dados, carregando, erro } = useApi<Solicitacao[]>('/api/me/solicitacoes');
  const [aberta, setAberta] = useState<number | null>(null);
  if (carregando) return <Carregando />;
  if (erro) return <Alerta tipo="erro">{erro}</Alerta>;
  return (
    <>
      <div className="linha-entre" style={{ marginBottom: 14 }}>
        <h2 style={{ fontSize: '1.25rem', margin: 0 }}>Minhas solicitações</h2>
        <Link to="/minha-conta/solicitacoes/nova" className="botao botao-pequeno">Nova solicitação</Link>
      </div>
      {!dados?.length ? <Vazio>Nenhuma solicitação enviada.</Vazio> : (
        <div className="pilha">
          {dados.map((s) => (
            <article key={s.id} className="cartao">
              <div className="linha-entre">
                <div><strong>{s.protocolo}</strong> · {rotulo(s.tipo)}<div>{s.titulo}</div></div>
                <Status valor={s.status} />
              </div>
              <button className="botao-link" onClick={() => setAberta(aberta === s.id ? null : s.id)} aria-expanded={aberta === s.id}>{aberta === s.id ? 'Ocultar detalhes' : 'Ver andamento'}</button>
              {aberta === s.id && (
                <div style={{ marginTop: 12 }}>
                  <p style={{ whiteSpace: 'pre-line' }}>{s.descricao}</p>
                  {s.anexos.length > 0 && <p>Anexos: {s.anexos.map((a) => <button key={a.id} className="botao-link" style={{ marginRight: 10 }} onClick={() => baixar(`/api/arquivos/${a.id}`, undefined, a.nomeOriginal)}>{a.nomeOriginal}</button>)}</p>}
                  <ul className="linha-tempo">
                    {s.historico.map((h) => <li key={h.id}><strong>{dataHora(h.criadoEm)}</strong> — {h.autor}{h.statusNovo && h.statusNovo !== h.statusAnterior && <> · <Status valor={h.statusNovo} /></>}{h.mensagem && <div>{h.mensagem}</div>}</li>)}
                  </ul>
                </div>
              )}
            </article>
          ))}
        </div>
      )}
    </>
  );
}

const TIPOS_SOLICITACAO = ['DESCARTE_IRREGULAR', 'PROBLEMA_PONTO', 'SOLICITAR_RECOLHIMENTO', 'SUGERIR_PONTO', 'SUGESTAO'];

export function NovaSolicitacao() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const toast = useToast();
  const bairros = useApi<Bairro[]>('/api/publico/bairros');
  const pontos = useApi<PontoPublico[]>('/api/publico/pontos');
  const [f, setF] = useState({ tipo: params.get('tipo') ?? 'DESCARTE_IRREGULAR', titulo: '', descricao: '', bairroId: '', pontoId: params.get('pontoId') ?? '', endereco: '' });
  const [coords, setCoords] = useState<{ latitude: number; longitude: number } | null>(null);
  const [arquivos, setArquivos] = useState<File[]>([]);
  const [erro, setErro] = useState<string | null>(null);
  const [ocupado, setOcupado] = useState(false);

  const enviar = async (e: FormEvent) => {
    e.preventDefault();
    setErro(null);
    if (f.titulo.trim().length < 5) return setErro('Informe um título com pelo menos 5 caracteres.');
    if (f.descricao.trim().length < 10) return setErro('Descreva a solicitação com pelo menos 10 caracteres.');
    if (f.tipo === 'PROBLEMA_PONTO' && !f.pontoId) return setErro('Selecione o ponto de coleta.');
    if (arquivos.some((a) => a.size > 5 * 1024 * 1024)) return setErro('Cada foto deve ter no máximo 5 MB.');
    setOcupado(true);
    try {
      const s = await api<Solicitacao>('/api/me/solicitacoes', {
        metodo: 'POST',
        corpo: { ...f, bairroId: f.bairroId ? Number(f.bairroId) : null, pontoId: f.pontoId ? Number(f.pontoId) : null, latitude: coords?.latitude ?? null, longitude: coords?.longitude ?? null },
      });
      for (const a of arquivos.slice(0, 5)) {
        const fd = new FormData();
        fd.append('arquivo', a);
        await api(`/api/me/solicitacoes/${s.id}/anexos`, { metodo: 'POST', formulario: fd });
      }
      toast(`Solicitação registrada. Protocolo ${s.protocolo}.`);
      navigate('/minha-conta/solicitacoes');
    } catch (e) {
      setErro((e as Error).message);
    } finally {
      setOcupado(false);
    }
  };

  const localizar = () => navigator.geolocation?.getCurrentPosition((p) => setCoords({ latitude: p.coords.latitude, longitude: p.coords.longitude }), () => setErro('Não foi possível obter a localização.'));

  return (
    <div className="cartao" style={{ maxWidth: 760 }}>
      <h2 style={{ fontSize: '1.3rem' }}>Nova solicitação</h2>
      {erro && <Alerta tipo="erro">{erro}</Alerta>}
      <form onSubmit={enviar} noValidate>
        <div className="campo">
          <label htmlFor="s-tipo">Tipo</label>
          <select id="s-tipo" value={f.tipo} onChange={(e) => setF({ ...f, tipo: e.target.value })}>{TIPOS_SOLICITACAO.map((t) => <option key={t} value={t}>{rotulo(t)}</option>)}</select>
          {f.tipo === 'SOLICITAR_RECOLHIMENTO' && <span className="ajuda">O recolhimento depende da disponibilidade do serviço; a Prefeitura informará pelo protocolo.</span>}
        </div>
        <div className="campo"><label htmlFor="s-titulo">Título</label><input id="s-titulo" value={f.titulo} maxLength={200} onChange={(e) => setF({ ...f, titulo: e.target.value })} /></div>
        <div className="campo"><label htmlFor="s-desc">Descrição</label><textarea id="s-desc" value={f.descricao} maxLength={5000} onChange={(e) => setF({ ...f, descricao: e.target.value })} /></div>
        <div className="form-grade">
          <div className="campo"><label htmlFor="s-bairro">Bairro</label><select id="s-bairro" value={f.bairroId} onChange={(e) => setF({ ...f, bairroId: e.target.value })}><option value="">Selecione</option>{(bairros.dados ?? []).map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}</select></div>
          <div className="campo"><label htmlFor="s-ponto">Ponto de coleta (se aplicável)</label><select id="s-ponto" value={f.pontoId} onChange={(e) => setF({ ...f, pontoId: e.target.value })}><option value="">Nenhum</option>{(pontos.dados ?? []).map((p) => <option key={p.id} value={p.id}>{p.nome}</option>)}</select></div>
        </div>
        <div className="campo"><label htmlFor="s-end">Endereço ou referência</label><input id="s-end" value={f.endereco} maxLength={255} onChange={(e) => setF({ ...f, endereco: e.target.value })} /></div>
        <div className="linha" style={{ marginBottom: 14 }}>
          <button type="button" className="botao botao-secundario botao-pequeno" onClick={localizar}>Usar minha localização</button>
          {coords && <span className="selo">Localização anexada</span>}
        </div>
        <div className="campo">
          <label htmlFor="s-fotos">Fotografias (até 5, JPG/PNG/WEBP, 5 MB cada)</label>
          <input id="s-fotos" type="file" accept="image/jpeg,image/png,image/webp" multiple onChange={(e) => setArquivos(Array.from(e.target.files ?? []).slice(0, 5))} />
        </div>
        <button className="botao" type="submit" disabled={ocupado}>{ocupado ? 'Enviando…' : 'Enviar solicitação'}</button>
      </form>
    </div>
  );
}

function Notificacoes({ aoMudar }: { aoMudar: () => void }) {
  const [pagina, setPagina] = useState(0);
  const { dados, carregando, recarregar } = useApi<Pagina<Notificacao>>('/api/me/notificacoes', { pagina });
  const todas = async () => { await api('/api/me/notificacoes/lidas', { metodo: 'POST' }); void recarregar(); aoMudar(); };
  const lida = async (n: Notificacao) => { if (!n.lida) { await api(`/api/me/notificacoes/${n.id}/lida`, { metodo: 'POST' }); void recarregar(); aoMudar(); } };
  if (carregando) return <Carregando />;
  if (!dados?.conteudo.length) return <Vazio>Sem notificações.</Vazio>;
  return (
    <>
      <div className="linha-entre" style={{ marginBottom: 12 }}><span /><button className="botao botao-secundario botao-pequeno" onClick={todas}>Marcar todas como lidas</button></div>
      <div className="pilha">
        {dados.conteudo.map((n) => (
          <div key={n.id} className="cartao" style={{ padding: 16, borderLeft: n.lida ? undefined : '4px solid var(--verde-600)' }} onClick={() => lida(n)}>
            <div className="linha-entre"><strong>{n.titulo}</strong><small className="texto-suave">{dataHora(n.criadoEm)}</small></div>
            <div>{n.mensagem}</div>
            {n.link && <Link to={n.link}>Ver</Link>}
          </div>
        ))}
      </div>
      <Paginacao pagina={dados.pagina} totalPaginas={dados.totalPaginas} aoMudar={setPagina} />
    </>
  );
}

function MeusDadosForm() {
  const toast = useToast();
  const { dados, carregando } = useApi<MeusDados>('/api/me');
  const bairros = useApi<Bairro[]>('/api/publico/bairros');
  const [f, setF] = useState({ nome: '', telefone: '', bairroId: '', endereco: '' });
  const [senha, setSenha] = useState({ senhaAtual: '', novaSenha: '' });
  const [erro, setErro] = useState<string | null>(null);
  useEffect(() => {
    if (dados) setF({ nome: dados.nome, telefone: dados.telefone ? mascararTelefone(dados.telefone) : '', bairroId: dados.bairroId ? String(dados.bairroId) : '', endereco: dados.endereco ?? '' });
  }, [dados]);
  if (carregando || !dados) return <Carregando />;
  const salvar = async (e: FormEvent) => {
    e.preventDefault();
    setErro(null);
    try {
      await api('/api/me', { metodo: 'PUT', corpo: { ...f, bairroId: f.bairroId ? Number(f.bairroId) : null } });
      toast('Dados atualizados.');
    } catch (e) { setErro((e as Error).message); }
  };
  const trocarSenha = async (e: FormEvent) => {
    e.preventDefault();
    if (!senhaForte(senha.novaSenha)) return setErro('A nova senha deve ter de 8 a 72 caracteres, com letras e números.');
    try {
      await api('/api/me/senha', { metodo: 'POST', corpo: senha });
      toast('Senha alterada.');
      setSenha({ senhaAtual: '', novaSenha: '' });
    } catch (e) { setErro((e as Error).message); }
  };
  return (
    <div className="grade grade-2">
      <form className="cartao" onSubmit={salvar} noValidate>
        <h2 style={{ fontSize: '1.2rem' }}>Dados cadastrais</h2>
        {erro && <Alerta tipo="erro">{erro}</Alerta>}
        <dl className="detalhes-grade" style={{ marginBottom: 14 }}>
          <dt>E-mail</dt><dd>{dados.email}</dd>
          {dados.cpfMascarado && <><dt>CPF</dt><dd>{dados.cpfMascarado}</dd></>}
          <dt>Cadastro</dt><dd>{data(dados.criadoEm)}</dd>
        </dl>
        <div className="campo"><label htmlFor="d-nome">Nome</label><input id="d-nome" value={f.nome} onChange={(e) => setF({ ...f, nome: e.target.value })} /></div>
        <div className="campo"><label htmlFor="d-tel">Telefone</label><input id="d-tel" value={f.telefone} onChange={(e) => setF({ ...f, telefone: mascararTelefone(e.target.value) })} /></div>
        <div className="campo"><label htmlFor="d-bairro">Bairro</label><select id="d-bairro" value={f.bairroId} onChange={(e) => setF({ ...f, bairroId: e.target.value })}><option value="">—</option>{(bairros.dados ?? []).map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}</select></div>
        <div className="campo"><label htmlFor="d-end">Endereço</label><input id="d-end" value={f.endereco} onChange={(e) => setF({ ...f, endereco: e.target.value })} /></div>
        <button className="botao" type="submit">Salvar</button>
      </form>
      <form className="cartao" onSubmit={trocarSenha} noValidate>
        <h2 style={{ fontSize: '1.2rem' }}>Alterar senha</h2>
        <div className="campo"><label htmlFor="d-sa">Senha atual</label><input id="d-sa" type="password" autoComplete="current-password" value={senha.senhaAtual} onChange={(e) => setSenha({ ...senha, senhaAtual: e.target.value })} /></div>
        <div className="campo"><label htmlFor="d-sn">Nova senha</label><input id="d-sn" type="password" autoComplete="new-password" value={senha.novaSenha} onChange={(e) => setSenha({ ...senha, novaSenha: e.target.value })} /></div>
        <button className="botao" type="submit">Alterar senha</button>
        <p className="texto-suave" style={{ fontSize: '0.85rem', marginTop: 14 }}>Para alterar e-mail ou CPF, ou solicitar a exclusão dos seus dados, procure o atendimento da Prefeitura (LGPD).</p>
      </form>
    </div>
  );
}
