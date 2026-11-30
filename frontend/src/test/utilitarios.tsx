import { render } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import type { ReactElement } from 'react';
import { vi } from 'vitest';
import { AuthProvider } from '../auth/AuthContext';
import { ToastProvider } from '../componentes/Toast';
import { salvarSessao } from '../api/cliente';

type Resposta = { status?: number; body?: unknown; headers?: Record<string, string> };
type Rota = (url: URL, init: RequestInit) => Resposta | Promise<Resposta>;

/** Substitui o fetch global por um roteador simples: chave "MÉTODO /caminho". */
export function mockFetch(rotas: Record<string, Rota | Resposta>) {
  const chamadas: { metodo: string; url: URL; corpo?: unknown }[] = [];
  const fn = vi.fn(async (input: RequestInfo | URL, init: RequestInit = {}) => {
    const url = new URL(String(input), 'http://localhost');
    const metodo = (init.method ?? 'GET').toUpperCase();
    let corpo: unknown;
    if (typeof init.body === 'string') corpo = JSON.parse(init.body);
    chamadas.push({ metodo, url, corpo });
    const r = rotas[`${metodo} ${url.pathname}`];
    if (!r) return new Response(JSON.stringify({ mensagem: `rota não mockada ${metodo} ${url.pathname}` }), { status: 404, headers: { 'content-type': 'application/json' } });
    const res = typeof r === 'function' ? await r(url, init) : r;
    return new Response(res.body === undefined ? null : JSON.stringify(res.body), { status: res.status ?? 200, headers: { 'content-type': 'application/json', ...res.headers } });
  });
  vi.stubGlobal('fetch', fn);
  return { fn, chamadas };
}

export function renderizar(ui: ReactElement, { rota = '/', caminho = '*' }: { rota?: string; caminho?: string } = {}) {
  return render(
    <MemoryRouter initialEntries={[rota]}>
      <AuthProvider>
        <ToastProvider>
          <Routes>
            <Route path={caminho} element={ui} />
            <Route path="/entrar" element={<div>Tela de login</div>} />
            <Route path="/minha-conta" element={<div>Área do cidadão</div>} />
            <Route path="/admin" element={<div>Painel administrativo</div>} />
            <Route path="/acesso-negado" element={<div>Acesso negado</div>} />
          </Routes>
        </ToastProvider>
      </AuthProvider>
    </MemoryRouter>,
  );
}

export function logar(perfis: string[], tipo: 'CIDADAO' | 'FUNCIONARIO' = 'CIDADAO') {
  salvarSessao({ tokenAcesso: 'token', refreshToken: 'refresh', usuario: { id: 1, nome: 'Maria Teste', email: 'maria@teste.local', tipo, perfis, emailConfirmado: true } });
}
