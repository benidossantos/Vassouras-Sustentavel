import { useState } from 'react';
import { api, baixar } from '../../api/cliente';
import type { Pagina } from '../../api/tipos';
import { useApi } from '../../hooks/useApi';
import { Alerta, Carregando, Confirmar, Paginacao, Status, Vazio } from '../../componentes/Ui';
import { useToast } from '../../componentes/Toast';
import { dataHora, rotulo } from '../../utilitarios/formato';

interface Campo { nome: string; descricao: string; obrigatorio: boolean; exemplo: string }
interface Template { tipo: string; titulo: string; descricao: string; chave: string; campos: Campo[] }
interface Imp { id: number; lote: string; tipo: string; nomeArquivo: string; modo: string; status: string; totalLinhas: number; inseridos: number; atualizados: number; ignorados: number; rejeitados: number; conflitos: number; mensagem?: string; responsavel: string; criadoEm: string }
interface Item { id: number; linha: number; chaveNegocio?: string; dados: Record<string, string>; acao: string; erros: string[]; resultado?: string }
interface Analise { importacao: Imp; colunasArquivo: string[]; mapeamento: Record<string, string>; itens: Item[] }

export default function Importacao() {
  const toast = useToast();
  const templates = useApi<Template[]>('/api/admin/importacoes/templates');
  const [pagina, setPagina] = useState(0);
  const historico = useApi<Pagina<Imp>>('/api/admin/importacoes', { pagina });
  const [tipo, setTipo] = useState('');
  const [modo, setModo] = useState('UPSERT');
  const [arquivo, setArquivo] = useState<File | null>(null);
  const [mapeamento, setMapeamento] = useState<Record<string, string>>({});
  const [analise, setAnalise] = useState<Analise | null>(null);
  const [filtro, setFiltro] = useState('');
  const [ocupado, setOcupado] = useState(false);
  const [erro, setErro] = useState<string | null>(null);
  const [confirmar, setConfirmar] = useState(false);
  const tpl = templates.dados?.find((t) => t.tipo === tipo);

  const analisar = async (map?: Record<string, string>) => {
    if (!arquivo || !tipo) return;
    setOcupado(true);
    setErro(null);
    try {
      const fd = new FormData();
      fd.append('arquivo', arquivo);
      fd.append('tipo', tipo);
      fd.append('modo', modo);
      if (map) fd.append('mapeamento', JSON.stringify(map));
      const r = await api<Analise>('/api/admin/importacoes/analise', { metodo: 'POST', formulario: fd });
      if (analise && analise.importacao.status === 'ANALISADA') await api(`/api/admin/importacoes/${analise.importacao.id}/cancelar`, { metodo: 'POST' }).catch(() => undefined);
      setAnalise(r);
      setMapeamento(r.mapeamento);
      void historico.recarregar();
    } catch (e) { setErro((e as Error).message); } finally { setOcupado(false); }
  };

  const confirmarImportacao = async () => {
    if (!analise) return;
    setOcupado(true);
    try {
      const r = await api<Imp>(`/api/admin/importacoes/${analise.importacao.id}/confirmar`, { metodo: 'POST' });
      toast(r.mensagem ?? 'Importação concluída.');
      setConfirmar(false);
      setAnalise(await api<Analise>(`/api/admin/importacoes/${r.id}`));
      void historico.recarregar();
    } catch (e) { setErro((e as Error).message); setConfirmar(false); } finally { setOcupado(false); }
  };

  const cancelar = async () => {
    if (!analise) return;
    await api(`/api/admin/importacoes/${analise.importacao.id}/cancelar`, { metodo: 'POST' }).catch(() => undefined);
    setAnalise(null);
    void historico.recarregar();
  };

  const itens = (analise?.itens ?? []).filter((i) => !filtro || i.acao === filtro);
  const imp = analise?.importacao;

  return (
    <>
      <h1>Importação de planilhas</h1>
      <p className="texto-suave">Fluxo: escolha o tipo, baixe o template oficial, envie o arquivo (CSV ou XLSX), confira o mapeamento e a pré-visualização e confirme. Duplicidades e relacionamentos inexistentes são identificados antes da gravação; nenhum registro é excluído por ausência na planilha.</p>
      {erro && <Alerta tipo="erro">{erro}</Alerta>}
      <div className="cartao" style={{ marginBottom: 20 }}>
        <div className="form-grade">
          <div className="campo"><label htmlFor="i-t">1. Tipo de planilha</label><select id="i-t" value={tipo} onChange={(e) => { setTipo(e.target.value); setAnalise(null); setMapeamento({}); }}><option value="">Selecione</option>{(templates.dados ?? []).map((t) => <option key={t.tipo} value={t.tipo}>{t.titulo}</option>)}</select></div>
          <div className="campo"><label htmlFor="i-m">Modo</label><select id="i-m" value={modo} onChange={(e) => setModo(e.target.value)}><option value="UPSERT">Inserir novos e atualizar existentes</option><option value="SOMENTE_NOVOS">Inserir somente novos e ignorar existentes</option></select></div>
          <div className="campo"><label htmlFor="i-a">2. Arquivo (CSV ou XLSX)</label><input id="i-a" type="file" accept=".csv,.xlsx" onChange={(e) => { setArquivo(e.target.files?.[0] ?? null); setAnalise(null); }} /></div>
        </div>
        {tpl && (
          <>
            <p><strong>{tpl.titulo}:</strong> {tpl.descricao} Identificador de negócio: <code>{tpl.chave}</code>.</p>
            <div className="linha" style={{ marginBottom: 12 }}>
              <button className="botao botao-secundario botao-pequeno" onClick={() => baixar(`/api/admin/importacoes/templates/${tpl.tipo}`, { formato: 'xlsx' })}>Baixar template XLSX</button>
              <button className="botao botao-secundario botao-pequeno" onClick={() => baixar(`/api/admin/importacoes/templates/${tpl.tipo}`, { formato: 'csv' })}>Baixar template CSV</button>
            </div>
            <details><summary>Colunas do template</summary>
              <div className="tabela-wrap" style={{ marginTop: 8 }}><table className="tabela"><thead><tr><th>Coluna</th><th>Obrigatória</th><th>Descrição</th><th>Exemplo</th></tr></thead>
                <tbody>{tpl.campos.map((c) => <tr key={c.nome}><td><code>{c.nome}</code></td><td>{c.obrigatorio ? 'Sim' : 'Não'}</td><td>{c.descricao}</td><td>{c.exemplo}</td></tr>)}</tbody></table></div>
            </details>
          </>
        )}
        <button className="botao" style={{ marginTop: 14 }} disabled={!tipo || !arquivo || ocupado} onClick={() => analisar()}>{ocupado ? 'Processando…' : '3. Analisar arquivo'}</button>
      </div>

      {analise && imp && tpl && (
        <div className="cartao" style={{ marginBottom: 20 }}>
          <div className="linha-entre"><h2 style={{ fontSize: '1.25rem', margin: 0 }}>Lote {imp.lote} — {imp.nomeArquivo}</h2><Status valor={imp.status} /></div>
          {imp.status === 'ANALISADA' && (
            <>
              <h3 style={{ marginTop: 14 }}>4. Mapeamento de colunas</h3>
              <div className="form-grade">
                {tpl.campos.map((c) => (
                  <div className="campo" key={c.nome}><label htmlFor={`map-${c.nome}`}>{c.nome}{c.obrigatorio ? ' *' : ''}</label>
                    <select id={`map-${c.nome}`} value={mapeamento[c.nome] ?? ''} onChange={(e) => setMapeamento({ ...mapeamento, [c.nome]: e.target.value })}>
                      <option value="">(não importar)</option>{analise.colunasArquivo.map((col) => <option key={col} value={col}>{col}</option>)}
                    </select></div>
                ))}
              </div>
              <button className="botao botao-secundario botao-pequeno" disabled={ocupado} onClick={() => analisar(mapeamento)}>Reanalisar com este mapeamento</button>
            </>
          )}
          <h3 style={{ marginTop: 18 }}>{imp.status === 'IMPORTADA' ? 'Relatório final' : '5. Pré-visualização e validação'}</h3>
          <div className="grade grade-4" style={{ marginBottom: 12 }}>
            <div className="cartao cartao-metrica"><div className="valor">{imp.totalLinhas}</div><div className="rotulo">linhas lidas</div></div>
            <div className="cartao cartao-metrica"><div className="valor">{imp.inseridos}</div><div className="rotulo">{imp.status === 'IMPORTADA' ? 'inseridos' : 'novos'}</div></div>
            <div className="cartao cartao-metrica"><div className="valor">{imp.atualizados}</div><div className="rotulo">{imp.status === 'IMPORTADA' ? 'atualizados' : 'a atualizar'}</div></div>
            <div className="cartao cartao-metrica"><div className="valor">{imp.ignorados}</div><div className="rotulo">ignorados</div></div>
            <div className="cartao cartao-metrica"><div className="valor" style={{ color: 'var(--perigo)' }}>{imp.rejeitados}</div><div className="rotulo">inválidos</div></div>
            <div className="cartao cartao-metrica"><div className="valor" style={{ color: '#7a4b05' }}>{imp.conflitos}</div><div className="rotulo">conflitos (revisão)</div></div>
          </div>
          {imp.mensagem && <Alerta tipo="sucesso">{imp.mensagem}</Alerta>}
          <div className="linha" style={{ marginBottom: 10 }}>
            <label htmlFor="i-f">Filtrar:</label>
            <select id="i-f" value={filtro} onChange={(e) => setFiltro(e.target.value)} style={{ maxWidth: 240 }}><option value="">Todas as linhas</option>{['NOVO', 'ATUALIZAR', 'IGNORAR', 'INVALIDO', 'CONFLITO'].map((a) => <option key={a} value={a}>{rotulo(a)}</option>)}</select>
            {(imp.rejeitados > 0 || imp.conflitos > 0 || imp.ignorados > 0) && <button className="botao botao-secundario botao-pequeno" onClick={() => baixar(`/api/admin/importacoes/${imp.id}/erros`)}>Baixar relatório de erros (CSV)</button>}
          </div>
          <div className="tabela-wrap" style={{ maxHeight: 420 }}><table className="tabela"><thead><tr><th>Linha</th><th>Identificador</th><th>Ação</th><th>Erros / observações</th><th>Resultado</th></tr></thead>
            <tbody>{itens.slice(0, 500).map((i) => <tr key={i.id}><td>{i.linha}</td><td>{i.chaveNegocio}</td><td><Status valor={i.acao} /></td><td style={{ fontSize: '0.85rem' }}>{i.erros.join('; ')}</td><td>{i.resultado ?? '—'}</td></tr>)}</tbody></table></div>
          {imp.status === 'ANALISADA' && (
            <div className="linha" style={{ marginTop: 14, justifyContent: 'flex-end' }}>
              <button className="botao botao-secundario" onClick={cancelar}>Cancelar</button>
              <button className="botao" disabled={ocupado || imp.inseridos + imp.atualizados === 0} onClick={() => setConfirmar(true)}>6. Confirmar importação</button>
            </div>
          )}
        </div>
      )}

      <h2 style={{ fontSize: '1.25rem' }}>Histórico de importações</h2>
      {historico.carregando && !historico.dados ? <Carregando /> : !historico.dados?.conteudo.length ? <Vazio>Nenhuma importação realizada.</Vazio> : (
        <div className="tabela-wrap"><table className="tabela"><thead><tr><th>Data</th><th>Lote</th><th>Tipo</th><th>Arquivo</th><th>Responsável</th><th>Modo</th><th>Linhas</th><th>Ins.</th><th>Atu.</th><th>Ign.</th><th>Rej.</th><th>Conf.</th><th>Situação</th><th></th></tr></thead>
          <tbody>{historico.dados.conteudo.map((h) => (
            <tr key={h.id}><td>{dataHora(h.criadoEm)}</td><td>{h.lote}</td><td>{h.tipo}</td><td>{h.nomeArquivo}</td><td>{h.responsavel}</td><td>{rotulo(h.modo)}</td><td>{h.totalLinhas}</td><td>{h.inseridos}</td><td>{h.atualizados}</td><td>{h.ignorados}</td><td>{h.rejeitados}</td><td>{h.conflitos}</td><td><Status valor={h.status} /></td>
              <td className="acoes"><span className="linha" style={{ gap: 6 }}><button className="botao botao-secundario botao-pequeno" onClick={async () => { const a = await api<Analise>(`/api/admin/importacoes/${h.id}`); setTipo(h.tipo); setAnalise(a); setMapeamento(a.mapeamento); }}>Ver</button>
                <button className="botao botao-secundario botao-pequeno" onClick={() => baixar(`/api/admin/importacoes/${h.id}/erros`)}>Erros</button></span></td></tr>
          ))}</tbody></table></div>
      )}
      {historico.dados && <Paginacao pagina={historico.dados.pagina} totalPaginas={historico.dados.totalPaginas} aoMudar={setPagina} />}
      <Confirmar aberto={confirmar} titulo="Confirmar importação" ocupado={ocupado} aoCancelar={() => setConfirmar(false)} aoConfirmar={confirmarImportacao}
        mensagem={<p>Serão gravados <strong>{imp?.inseridos}</strong> registros novos e <strong>{imp?.atualizados}</strong> atualizações em uma única transação. Linhas inválidas ou em conflito não serão importadas. Continuar?</p>} />
    </>
  );
}
