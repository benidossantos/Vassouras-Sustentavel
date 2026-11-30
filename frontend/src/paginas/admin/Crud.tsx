import { useEffect, useState, type FormEvent, type ReactNode } from 'react';
import { api, ErroApi } from '../../api/cliente';
import type { Pagina } from '../../api/tipos';
import { useApi } from '../../hooks/useApi';
import { Alerta, Carregando, Modal, Paginacao, Vazio } from '../../componentes/Ui';
import { useToast } from '../../componentes/Toast';

export type Opcao = { valor: string | number; rotulo: string };
export interface CampoForm {
  nome: string;
  rotulo: string;
  tipo?: 'texto' | 'textarea' | 'numero' | 'select' | 'multi' | 'check' | 'data' | 'hora' | 'email' | 'senha';
  opcoes?: Opcao[];
  obrigatorio?: boolean;
  ajuda?: string;
  cheio?: boolean;
  passo?: string;
  somenteCriacao?: boolean;
}
export interface Coluna<T> { titulo: string; valor: (x: T) => ReactNode }

type Valores = Record<string, unknown>;

export function opcoesEnum(valores: string[], rotular: (v: string) => string): Opcao[] {
  return valores.map((v) => ({ valor: v, rotulo: rotular(v) }));
}

export function Formulario({ campos, valores, setValores, erros, editando }: { campos: CampoForm[]; valores: Valores; setValores: (v: Valores) => void; erros: Record<string, string>; editando: boolean }) {
  const set = (k: string, v: unknown) => setValores({ ...valores, [k]: v });
  return (
    <div className="form-grade">
      {campos.filter((c) => !(c.somenteCriacao && editando)).map((c) => {
        const id = `f-${c.nome}`;
        const erro = erros[c.nome];
        const comum = { id, 'aria-invalid': !!erro, required: c.obrigatorio };
        const v = valores[c.nome];
        let controle: ReactNode;
        switch (c.tipo) {
          case 'textarea':
            controle = <textarea {...comum} value={(v as string) ?? ''} onChange={(e) => set(c.nome, e.target.value)} />;
            break;
          case 'select':
            controle = (
              <select {...comum} value={v === null || v === undefined ? '' : String(v)} onChange={(e) => set(c.nome, e.target.value)}>
                <option value="">{c.obrigatorio ? 'Selecione' : '—'}</option>
                {(c.opcoes ?? []).map((o) => <option key={o.valor} value={o.valor}>{o.rotulo}</option>)}
              </select>
            );
            break;
          case 'multi': {
            const sel = new Set(((v as (string | number)[]) ?? []).map(String));
            controle = (
              <div className="lista-checks" role="group" aria-labelledby={`${id}-r`}>
                {(c.opcoes ?? []).map((o) => (
                  <label key={o.valor}><input type="checkbox" checked={sel.has(String(o.valor))} onChange={(e) => {
                    const n = new Set(sel);
                    if (e.target.checked) n.add(String(o.valor)); else n.delete(String(o.valor));
                    set(c.nome, [...n]);
                  }} />{o.rotulo}</label>
                ))}
                {!(c.opcoes ?? []).length && <span className="texto-suave">Nenhuma opção cadastrada.</span>}
              </div>
            );
            break;
          }
          case 'check':
            return (
              <div key={c.nome} className="campo-check" style={{ gridColumn: c.cheio ? '1 / -1' : undefined, alignSelf: 'end' }}>
                <input id={id} type="checkbox" checked={!!v} onChange={(e) => set(c.nome, e.target.checked)} />
                <label htmlFor={id}>{c.rotulo}</label>
              </div>
            );
          default:
            controle = (
              <input {...comum} type={c.tipo === 'numero' ? 'number' : c.tipo === 'data' ? 'date' : c.tipo === 'hora' ? 'time' : c.tipo === 'email' ? 'email' : c.tipo === 'senha' ? 'password' : 'text'}
                step={c.passo} value={v === null || v === undefined ? '' : String(v)} onChange={(e) => set(c.nome, e.target.value)} autoComplete={c.tipo === 'senha' ? 'new-password' : undefined} />
            );
        }
        return (
          <div key={c.nome} className="campo" style={{ gridColumn: c.cheio || c.tipo === 'textarea' || c.tipo === 'multi' ? '1 / -1' : undefined }}>
            <label htmlFor={c.tipo === 'multi' ? undefined : id} id={`${id}-r`}>{c.rotulo}{c.obrigatorio ? ' *' : ''}</label>
            {controle}
            {c.ajuda && <span className="ajuda">{c.ajuda}</span>}
            {erro && <span className="erro-campo">{erro}</span>}
          </div>
        );
      })}
    </div>
  );
}

/** Converte strings vazias em null e números quando o campo é numérico. */
export function normalizar(campos: CampoForm[], v: Valores): Valores {
  const r: Valores = { ...v };
  for (const c of campos) {
    const x = r[c.nome];
    if (c.tipo === 'multi') r[c.nome] = ((x as unknown[]) ?? []).map((i) => (isNaN(Number(i)) ? i : Number(i)));
    else if (c.tipo === 'check') r[c.nome] = !!x;
    else if (x === '' || x === undefined) r[c.nome] = null;
    else if (c.tipo === 'numero') r[c.nome] = Number(x);
    else if (c.tipo === 'select' && typeof x === 'string' && /^\d+$/.test(x) && c.opcoes?.some((o) => typeof o.valor === 'number')) r[c.nome] = Number(x);
  }
  return r;
}

export function validarObrigatorios(campos: CampoForm[], v: Valores, editando: boolean) {
  const e: Record<string, string> = {};
  for (const c of campos) {
    if (!c.obrigatorio || (c.somenteCriacao && editando)) continue;
    const x = v[c.nome];
    if (x === undefined || x === null || x === '' || (Array.isArray(x) && c.tipo !== 'multi' && x.length === 0)) e[c.nome] = 'Campo obrigatório';
  }
  return e;
}

interface CrudProps<T extends { id: number }> {
  titulo: string;
  descricao?: string;
  endpoint: string;
  paginado?: boolean;
  colunas: Coluna<T>[];
  campos: CampoForm[];
  inicial: Valores;
  paraForm: (x: T) => Valores;
  podeEditar?: boolean;
  podeCriar?: boolean;
  filtroTexto?: boolean;
  filtrosExtras?: (params: Valores, set: (p: Valores) => void) => ReactNode;
  acoes?: (x: T, recarregar: () => void) => ReactNode;
  rotuloNovo?: string;
  transformar?: (v: Valores) => Valores;
}

/** Tela administrativa genérica: listagem paginada com busca + formulário de criação/edição com validação. */
export function Crud<T extends { id: number }>(p: CrudProps<T>) {
  const toast = useToast();
  const [params, setParams] = useState<Valores>({ pagina: 0 });
  const lista = useApi<Pagina<T> | T[]>(p.endpoint, params as Record<string, string | number>);
  const [editando, setEditando] = useState<T | null>(null);
  const [aberto, setAberto] = useState(false);
  const [valores, setValores] = useState<Valores>(p.inicial);
  const [erros, setErros] = useState<Record<string, string>>({});
  const [erro, setErro] = useState<string | null>(null);
  const [ocupado, setOcupado] = useState(false);
  const [busca, setBusca] = useState('');

  useEffect(() => {
    const t = setTimeout(() => setParams((x) => (x.texto === busca ? x : { ...x, texto: busca, pagina: 0 })), 350);
    return () => clearTimeout(t);
  }, [busca]);

  const itens: T[] = Array.isArray(lista.dados) ? lista.dados : lista.dados?.conteudo ?? [];
  const pagina = Array.isArray(lista.dados) ? null : lista.dados;

  const abrir = (x: T | null) => {
    setEditando(x);
    setValores(x ? p.paraForm(x) : p.inicial);
    setErros({});
    setErro(null);
    setAberto(true);
  };

  const salvar = async (e: FormEvent) => {
    e.preventDefault();
    const v = validarObrigatorios(p.campos, valores, !!editando);
    setErros(v);
    if (Object.keys(v).length) return;
    setOcupado(true);
    setErro(null);
    try {
      let corpo = normalizar(p.campos, valores);
      if (p.transformar) corpo = p.transformar(corpo);
      await api(editando ? `${p.endpoint}/${editando.id}` : p.endpoint, { metodo: editando ? 'PUT' : 'POST', corpo });
      toast(editando ? 'Registro atualizado.' : 'Registro criado.');
      setAberto(false);
      void lista.recarregar();
    } catch (e) {
      if (e instanceof ErroApi && e.campos) setErros(e.campos);
      setErro((e as Error).message);
    } finally {
      setOcupado(false);
    }
  };

  return (
    <section>
      <div className="linha-entre" style={{ marginBottom: 14 }}>
        <div>
          <h1 style={{ marginBottom: 4 }}>{p.titulo}</h1>
          {p.descricao && <p className="texto-suave" style={{ margin: 0 }}>{p.descricao}</p>}
        </div>
        {(p.podeCriar ?? p.podeEditar) !== false && <button className="botao" onClick={() => abrir(null)}>{p.rotuloNovo ?? 'Novo cadastro'}</button>}
      </div>
      {(p.filtroTexto !== false || p.filtrosExtras) && (
        <div className="filtros">
          {p.filtroTexto !== false && (
            <div className="campo"><label htmlFor="crud-busca">Buscar</label><input id="crud-busca" value={busca} onChange={(e) => setBusca(e.target.value)} placeholder="Nome ou código" /></div>
          )}
          {p.filtrosExtras?.(params, (n) => setParams({ ...params, ...n, pagina: 0 }))}
        </div>
      )}
      {lista.erro && <Alerta tipo="erro">{lista.erro}</Alerta>}
      {lista.carregando && !lista.dados ? <Carregando /> : itens.length === 0 ? <Vazio>Nenhum registro encontrado.</Vazio> : (
        <div className="tabela-wrap">
          <table className="tabela">
            <thead><tr>{p.colunas.map((c) => <th key={c.titulo}>{c.titulo}</th>)}<th className="acoes">Ações</th></tr></thead>
            <tbody>
              {itens.map((x) => (
                <tr key={x.id}>
                  {p.colunas.map((c) => <td key={c.titulo}>{c.valor(x)}</td>)}
                  <td className="acoes">
                    <span className="linha" style={{ justifyContent: 'flex-end', gap: 6 }}>
                      {p.acoes?.(x, () => void lista.recarregar())}
                      {p.podeEditar !== false && <button className="botao botao-secundario botao-pequeno" onClick={() => abrir(x)}>Editar</button>}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {pagina && <Paginacao pagina={pagina.pagina} totalPaginas={pagina.totalPaginas} aoMudar={(n) => setParams({ ...params, pagina: n })} />}

      <Modal titulo={editando ? `Editar ${p.titulo.toLowerCase()}` : p.rotuloNovo ?? 'Novo cadastro'} aberto={aberto} aoFechar={() => setAberto(false)}
        rodape={<>
          <button className="botao botao-secundario" type="button" onClick={() => setAberto(false)}>Cancelar</button>
          <button className="botao" type="submit" form="form-crud" disabled={ocupado}>{ocupado ? 'Salvando…' : 'Salvar'}</button>
        </>}>
        {erro && <Alerta tipo="erro">{erro}</Alerta>}
        <form id="form-crud" onSubmit={salvar} noValidate>
          <Formulario campos={p.campos} valores={valores} setValores={setValores} erros={erros} editando={!!editando} />
        </form>
      </Modal>
    </section>
  );
}
