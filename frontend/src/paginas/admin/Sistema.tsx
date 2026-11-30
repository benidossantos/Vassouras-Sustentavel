import { useState } from 'react';
import { api, baixar } from '../../api/cliente';
import type { Pagina } from '../../api/tipos';
import { useApi } from '../../hooks/useApi';
import { Alerta, Carregando, Confirmar, Paginacao, Vazio } from '../../componentes/Ui';
import { useToast } from '../../componentes/Toast';
import { dataHora, numero } from '../../utilitarios/formato';

interface Aud { id: number; usuarioEmail?: string; acao: string; entidade: string; entidadeId?: string; detalhes?: string; ipOrigem?: string; criadoEm: string }
interface Backup { arquivo: string; tamanhoBytes: number; criadoEm: string }

export default function Sistema() {
  const toast = useToast();
  const [aba, setAba] = useState('Auditoria');
  const [f, setF] = useState({ entidade: '', acao: '', texto: '', pagina: 0 });
  const aud = useApi<Pagina<Aud>>(aba === 'Auditoria' ? '/api/admin/sistema/auditoria' : null, f);
  const backups = useApi<Backup[]>(aba === 'Backup' ? '/api/admin/sistema/backups' : null);
  const [gerar, setGerar] = useState(false);
  const [ocupado, setOcupado] = useState(false);
  return (
    <>
      <div className="abas" role="tablist">{['Auditoria', 'Backup'].map((a) => <button key={a} role="tab" aria-selected={aba === a} className={aba === a ? 'ativo' : ''} onClick={() => setAba(a)}>{a}</button>)}</div>
      {aba === 'Auditoria' && (
        <>
          <h1>Auditoria</h1>
          <p className="texto-suave">Registro imutável das operações administrativas (quem, quando, o quê e de onde). Senhas, tokens e CPF nunca são registrados.</p>
          <div className="filtros">
            <div className="campo"><label htmlFor="a-e">Entidade</label><input id="a-e" value={f.entidade} onChange={(e) => setF({ ...f, entidade: e.target.value, pagina: 0 })} placeholder="ex.: pontos_entrega" /></div>
            <div className="campo"><label htmlFor="a-a">Ação</label><input id="a-a" value={f.acao} onChange={(e) => setF({ ...f, acao: e.target.value, pagina: 0 })} placeholder="ex.: APROVAR_ENTREGA" /></div>
            <div className="campo"><label htmlFor="a-t">Texto</label><input id="a-t" value={f.texto} onChange={(e) => setF({ ...f, texto: e.target.value, pagina: 0 })} /></div>
          </div>
          {aud.carregando && !aud.dados ? <Carregando /> : !aud.dados?.conteudo.length ? <Vazio>Sem registros.</Vazio> : (
            <div className="tabela-wrap"><table className="tabela"><thead><tr><th>Data</th><th>Usuário</th><th>Ação</th><th>Entidade</th><th>ID</th><th>Detalhes</th><th>IP</th></tr></thead>
              <tbody>{aud.dados.conteudo.map((a) => <tr key={a.id}><td>{dataHora(a.criadoEm)}</td><td>{a.usuarioEmail ?? 'sistema'}</td><td>{a.acao}</td><td>{a.entidade}</td><td>{a.entidadeId}</td><td style={{ maxWidth: 420, fontSize: '0.82rem' }}>{a.detalhes}</td><td>{a.ipOrigem}</td></tr>)}</tbody></table></div>
          )}
          {aud.dados && <Paginacao pagina={aud.dados.pagina} totalPaginas={aud.dados.totalPaginas} aoMudar={(p) => setF({ ...f, pagina: p })} />}
        </>
      )}
      {aba === 'Backup' && (
        <>
          <h1>Backup do banco de dados</h1>
          <p className="texto-suave">Gera um backup completo do PostgreSQL em formato <code>.dump</code> (pg_dump -Fc), restaurável com <code>pg_restore</code>. Procedimento de restauração em <code>docs/BACKUP.md</code>.</p>
          <Alerta tipo="aviso">O arquivo contém dados pessoais. Armazene-o em local seguro e com acesso restrito, conforme a LGPD.</Alerta>
          <button className="botao" onClick={() => setGerar(true)} disabled={ocupado}>Gerar backup agora</button>
          <h2 style={{ fontSize: '1.2rem', marginTop: 20 }}>Backups disponíveis no servidor</h2>
          {backups.erro && <Alerta tipo="erro">{backups.erro}</Alerta>}
          {backups.carregando ? <Carregando /> : !backups.dados?.length ? <Vazio>Nenhum backup gerado.</Vazio> : (
            <div className="tabela-wrap"><table className="tabela"><thead><tr><th>Arquivo</th><th>Tamanho</th><th>Data</th><th></th></tr></thead>
              <tbody>{backups.dados.map((b) => <tr key={b.arquivo}><td>{b.arquivo}</td><td>{numero(b.tamanhoBytes / 1024, 1)} KB</td><td>{dataHora(b.criadoEm)}</td><td className="acoes"><button className="botao botao-secundario botao-pequeno" onClick={() => baixar(`/api/admin/sistema/backups/${b.arquivo}`, undefined, b.arquivo)}>Baixar</button></td></tr>)}</tbody></table></div>
          )}
          <Confirmar aberto={gerar} titulo="Gerar backup" ocupado={ocupado} aoCancelar={() => setGerar(false)} mensagem={<p>Gerar um backup completo do banco de dados agora? A operação é registrada na auditoria.</p>}
            aoConfirmar={async () => { setOcupado(true); try { const b = await api<Backup>('/api/admin/sistema/backups', { metodo: 'POST' }); toast(`Backup ${b.arquivo} gerado.`); setGerar(false); void backups.recarregar(); } catch (e) { toast((e as Error).message, true); setGerar(false); } finally { setOcupado(false); } }} />
        </>
      )}
    </>
  );
}
