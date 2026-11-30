import { useState } from 'react';
import { api } from '../../api/cliente';
import type { Bairro, Pagina } from '../../api/tipos';
import { useApi } from '../../hooks/useApi';
import { Alerta, Carregando, Confirmar, Paginacao, Status, Vazio } from '../../componentes/Ui';
import { useToast } from '../../componentes/Toast';
import { data, dataHora, numero, rotulo } from '../../utilitarios/formato';
import { Crud, opcoesEnum } from './Crud';

interface CidadaoAdmin { id: number; nome: string; email: string; cpfMascarado?: string; telefone?: string; bairro?: string; status: string; emailConfirmado: boolean; saldo: number; entregasBloqueadasAte?: string; ultimoAcessoEm?: string; criadoEm: string }
interface Funcionario { id: number; usuarioId: number; nome: string; email: string; matricula?: string; setor: string; cargo: string; perfis: string[]; status: string; ultimoAcessoEm?: string; criadoEm: string }

export function Cidadaos() {
  const toast = useToast();
  const [f, setF] = useState({ texto: '', bairroId: '', status: '', pagina: 0 });
  const { dados, carregando, erro, recarregar } = useApi<Pagina<CidadaoAdmin>>('/api/admin/cidadaos', f);
  const bairros = useApi<Pagina<Bairro>>('/api/admin/bairros', { tamanho: 200 });
  const [alterar, setAlterar] = useState<CidadaoAdmin | null>(null);
  const [motivo, setMotivo] = useState('');
  const bloqueado = (c: CidadaoAdmin) => c.entregasBloqueadasAte && new Date(c.entregasBloqueadasAte) > new Date();
  return (
    <>
      <h1>Cidadãos</h1>
      <p className="texto-suave">Dados pessoais exibidos de forma minimizada (CPF sempre mascarado). E-mail e telefone completos apenas para o administrador geral.</p>
      <div className="filtros">
        <div className="campo"><label htmlFor="c-t">Nome ou e-mail</label><input id="c-t" value={f.texto} onChange={(e) => setF({ ...f, texto: e.target.value, pagina: 0 })} /></div>
        <div className="campo"><label htmlFor="c-b">Bairro</label><select id="c-b" value={f.bairroId} onChange={(e) => setF({ ...f, bairroId: e.target.value, pagina: 0 })}><option value="">Todos</option>{(bairros.dados?.conteudo ?? []).map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}</select></div>
        <div className="campo"><label htmlFor="c-s">Situação</label><select id="c-s" value={f.status} onChange={(e) => setF({ ...f, status: e.target.value, pagina: 0 })}><option value="">Todas</option>{['ATIVO', 'INATIVO', 'BLOQUEADO'].map((s) => <option key={s} value={s}>{rotulo(s)}</option>)}</select></div>
      </div>
      {erro && <Alerta tipo="erro">{erro}</Alerta>}
      {carregando && !dados ? <Carregando /> : !dados?.conteudo.length ? <Vazio>Nenhum cidadão encontrado.</Vazio> : (
        <div className="tabela-wrap"><table className="tabela"><thead><tr><th>ID</th><th>Nome</th><th>E-mail</th><th>CPF</th><th>Bairro</th><th>Saldo</th><th>Cadastro</th><th>Situação</th><th></th></tr></thead>
          <tbody>{dados.conteudo.map((c) => (
            <tr key={c.id}><td>{c.id}</td><td>{c.nome}</td><td>{c.email}{!c.emailConfirmado && <div className="selo selo-alerta">não confirmado</div>}</td><td>{c.cpfMascarado}</td><td>{c.bairro ?? '—'}</td><td>{numero(c.saldo)}</td><td>{data(c.criadoEm)}</td>
              <td><Status valor={c.status} />{bloqueado(c) && <div className="selo selo-perigo" style={{ marginTop: 4 }}>Entregas bloqueadas até {dataHora(c.entregasBloqueadasAte)}</div>}</td>
              <td className="acoes"><span className="linha" style={{ gap: 6, justifyContent: 'flex-end' }}>
                {bloqueado(c) && <button className="botao botao-secundario botao-pequeno" onClick={async () => { try { await api(`/api/admin/cidadaos/${c.id}/desbloquear-entregas`, { metodo: 'POST' }); toast('Registros de entrega desbloqueados.'); void recarregar(); } catch (e) { toast((e as Error).message, true); } }}>Desbloquear entregas</button>}
                <button className="botao botao-secundario botao-pequeno" onClick={() => { setAlterar(c); setMotivo(''); }}>{c.status === 'ATIVO' ? 'Desativar' : 'Ativar'}</button>
              </span></td></tr>
          ))}</tbody></table></div>
      )}
      {dados && <Paginacao pagina={dados.pagina} totalPaginas={dados.totalPaginas} aoMudar={(p) => setF({ ...f, pagina: p })} />}
      <Confirmar aberto={!!alterar} titulo={alterar?.status === 'ATIVO' ? 'Desativar conta' : 'Ativar conta'} perigo={alterar?.status === 'ATIVO'} aoCancelar={() => setAlterar(null)}
        mensagem={<p>{alterar?.status === 'ATIVO' ? 'O cidadão não conseguirá mais entrar e suas sessões serão encerradas.' : 'O cidadão poderá voltar a acessar a plataforma.'}</p>}
        aoConfirmar={async () => {
          try { await api(`/api/admin/usuarios/${alterar!.id}/status`, { metodo: 'PATCH', corpo: { status: alterar!.status === 'ATIVO' ? 'INATIVO' : 'ATIVO', motivo } }); toast('Situação alterada.'); setAlterar(null); void recarregar(); } catch (e) { toast((e as Error).message, true); }
        }}>
        <div className="campo" style={{ marginTop: 12 }}><label htmlFor="c-mot">Motivo (registrado na auditoria)</label><input id="c-mot" value={motivo} onChange={(e) => setMotivo(e.target.value)} /></div>
      </Confirmar>
    </>
  );
}

const PERFIS = ['ADMIN', 'GESTOR_AMBIENTAL', 'OPERADOR_COLETA', 'FISCAL', 'GESTOR_CAMPANHAS'];

export function Funcionarios() {
  return (
    <Crud<Funcionario> titulo="Funcionários e permissões" descricao="Cadastro exclusivo do administrador geral. Não existe cadastro público de funcionários. Cada perfil libera apenas as operações correspondentes (RBAC)."
      endpoint="/api/admin/funcionarios" rotuloNovo="Novo funcionário"
      colunas={[{ titulo: 'Nome', valor: (f) => f.nome }, { titulo: 'E-mail institucional', valor: (f) => f.email }, { titulo: 'Setor / cargo', valor: (f) => `${f.setor} / ${f.cargo}` },
        { titulo: 'Perfis', valor: (f) => f.perfis.map(rotulo).join(', ') }, { titulo: 'Último acesso', valor: (f) => dataHora(f.ultimoAcessoEm) }, { titulo: 'Situação', valor: (f) => <Status valor={f.status} /> }]}
      campos={[{ nome: 'nome', rotulo: 'Nome', obrigatorio: true }, { nome: 'email', rotulo: 'E-mail institucional', tipo: 'email', obrigatorio: true },
        { nome: 'matricula', rotulo: 'Matrícula' }, { nome: 'setor', rotulo: 'Setor', obrigatorio: true }, { nome: 'cargo', rotulo: 'Cargo ou função', obrigatorio: true },
        { nome: 'status', rotulo: 'Situação da conta', tipo: 'select', opcoes: opcoesEnum(['ATIVO', 'INATIVO', 'BLOQUEADO'], rotulo) },
        { nome: 'senha', rotulo: 'Senha inicial', tipo: 'senha', ajuda: 'Obrigatória no cadastro. Na edição, preencha somente para redefinir. Mínimo 8 caracteres com letras e números.' },
        { nome: 'perfis', rotulo: 'Perfis de acesso', tipo: 'multi', obrigatorio: true, opcoes: opcoesEnum(PERFIS, rotulo) }]}
      inicial={{ status: 'ATIVO', perfis: [] }} paraForm={(f) => ({ ...f, senha: '' })} />
  );
}
