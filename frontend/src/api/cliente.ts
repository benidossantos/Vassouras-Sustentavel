// Cliente HTTP da API com renovação automática do token de acesso.
const BASE = (import.meta.env.VITE_API_URL as string | undefined) ?? '';

const CHAVE_SESSAO = 'vs.sessao';

export interface Sessao {
  tokenAcesso: string;
  refreshToken: string;
  usuario: UsuarioResumo;
}

export interface UsuarioResumo {
  id: number;
  nome: string;
  email: string;
  tipo: 'CIDADAO' | 'FUNCIONARIO';
  perfis: string[];
  emailConfirmado: boolean;
}

export class ErroApi extends Error {
  status: number;
  codigo: string;
  campos?: Record<string, string>;
  constructor(status: number, codigo: string, mensagem: string, campos?: Record<string, string>) {
    super(mensagem);
    this.status = status;
    this.codigo = codigo;
    this.campos = campos ?? undefined;
  }
}

type Ouvinte = (s: Sessao | null) => void;
const ouvintes = new Set<Ouvinte>();

export function lerSessao(): Sessao | null {
  try {
    const s = localStorage.getItem(CHAVE_SESSAO);
    return s ? (JSON.parse(s) as Sessao) : null;
  } catch {
    return null;
  }
}

export function salvarSessao(s: Sessao | null) {
  try {
    if (s) localStorage.setItem(CHAVE_SESSAO, JSON.stringify(s));
    else localStorage.removeItem(CHAVE_SESSAO);
  } catch {
    /* armazenamento indisponível */
  }
  ouvintes.forEach((o) => o(s));
}

export function aoMudarSessao(o: Ouvinte) {
  ouvintes.add(o);
  return () => ouvintes.delete(o);
}

let renovacao: Promise<boolean> | null = null;

async function renovar(): Promise<boolean> {
  const s = lerSessao();
  if (!s) return false;
  if (!renovacao) {
    renovacao = fetch(`${BASE}/api/auth/renovar`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken: s.refreshToken }),
    })
      .then(async (r) => {
        if (!r.ok) {
          salvarSessao(null);
          return false;
        }
        const nova = (await r.json()) as Sessao;
        salvarSessao({ tokenAcesso: nova.tokenAcesso, refreshToken: nova.refreshToken, usuario: nova.usuario });
        return true;
      })
      .catch(() => false)
      .finally(() => {
        renovacao = null;
      });
  }
  return renovacao;
}

export interface Opcoes {
  metodo?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
  corpo?: unknown;
  params?: Record<string, string | number | boolean | undefined | null>;
  formulario?: FormData;
  bruto?: boolean;
}

export function montarUrl(caminho: string, params?: Opcoes['params']) {
  const qs = new URLSearchParams();
  if (params) Object.entries(params).forEach(([k, v]) => v !== undefined && v !== null && v !== '' && qs.append(k, String(v)));
  const q = qs.toString();
  return `${BASE}${caminho}${q ? `?${q}` : ''}`;
}

async function executar(caminho: string, op: Opcoes, tentativa = 0): Promise<Response> {
  const s = lerSessao();
  const headers: Record<string, string> = {};
  if (s) headers.Authorization = `Bearer ${s.tokenAcesso}`;
  let body: BodyInit | undefined;
  if (op.formulario) body = op.formulario;
  else if (op.corpo !== undefined) {
    headers['Content-Type'] = 'application/json';
    body = JSON.stringify(op.corpo);
  }
  const r = await fetch(montarUrl(caminho, op.params), { method: op.metodo ?? 'GET', headers, body });
  if (r.status === 401 && s && tentativa === 0 && !caminho.startsWith('/api/auth/')) {
    if (await renovar()) return executar(caminho, op, 1);
  }
  return r;
}

export async function api<T = unknown>(caminho: string, op: Opcoes = {}): Promise<T> {
  let r: Response;
  try {
    r = await executar(caminho, op);
  } catch {
    throw new ErroApi(0, 'REDE', 'Não foi possível conectar ao servidor. Verifique sua conexão.');
  }
  if (!r.ok) {
    let corpo: { codigo?: string; mensagem?: string; campos?: Record<string, string> } = {};
    try {
      corpo = await r.json();
    } catch {
      /* sem corpo */
    }
    const msg = corpo.mensagem ?? (r.status === 403 ? 'Você não tem permissão para esta operação.' : r.status === 401 ? 'Sua sessão expirou. Entre novamente.' : 'Ocorreu um erro inesperado.');
    throw new ErroApi(r.status, corpo.codigo ?? String(r.status), msg, corpo.campos);
  }
  if (op.bruto) return r as unknown as T;
  if (r.status === 204) return undefined as T;
  const tipo = r.headers.get('content-type') ?? '';
  return (tipo.includes('application/json') ? r.json() : r.text()) as Promise<T>;
}

/** Baixa um arquivo autenticado e dispara o download no navegador. */
export async function baixar(caminho: string, params?: Opcoes['params'], nomePadrao = 'arquivo') {
  const r = await api<Response>(caminho, { params, bruto: true });
  const blob = await r.blob();
  const disp = r.headers.get('content-disposition') ?? '';
  const m = /filename\*?=(?:UTF-8'')?"?([^";]+)"?/i.exec(disp);
  const nome = m ? decodeURIComponent(m[1]) : nomePadrao;
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = nome;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 2000);
}

/** Obtém um blob autenticado (ex.: imagem do QR Code) para exibição. */
export async function obterBlobUrl(caminho: string) {
  const r = await api<Response>(caminho, { bruto: true });
  return URL.createObjectURL(await r.blob());
}
