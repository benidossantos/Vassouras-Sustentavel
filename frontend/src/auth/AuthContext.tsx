import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { api, aoMudarSessao, lerSessao, salvarSessao, type Sessao, type UsuarioResumo } from '../api/cliente';

interface ContextoAuth {
  usuario: UsuarioResumo | null;
  entrar: (email: string, senha: string) => Promise<UsuarioResumo>;
  sair: () => Promise<void>;
  temPerfil: (...perfis: string[]) => boolean;
  ehFuncionario: boolean;
}

const Ctx = createContext<ContextoAuth | null>(null);

export const PERFIS_FUNCIONARIO = ['ADMIN', 'GESTOR_AMBIENTAL', 'OPERADOR_COLETA', 'FISCAL', 'GESTOR_CAMPANHAS'];

export function AuthProvider({ children }: { children: ReactNode }) {
  const [sessao, setSessao] = useState<Sessao | null>(() => lerSessao());

  useEffect(() => {
    const off = aoMudarSessao(setSessao);
    return () => {
      off();
    };
  }, []);

  const entrar = useCallback(async (email: string, senha: string) => {
    const r = await api<Sessao>('/api/auth/login', { metodo: 'POST', corpo: { email, senha } });
    salvarSessao({ tokenAcesso: r.tokenAcesso, refreshToken: r.refreshToken, usuario: r.usuario });
    return r.usuario;
  }, []);

  const sair = useCallback(async () => {
    const s = lerSessao();
    try {
      if (s) await api('/api/auth/sair', { metodo: 'POST', corpo: { refreshToken: s.refreshToken } });
    } catch {
      /* encerra localmente mesmo sem resposta */
    }
    salvarSessao(null);
  }, []);

  const valor = useMemo<ContextoAuth>(() => {
    const usuario = sessao?.usuario ?? null;
    const temPerfil = (...perfis: string[]) => !!usuario && perfis.some((p) => usuario.perfis.includes(p));
    return { usuario, entrar, sair, temPerfil, ehFuncionario: temPerfil(...PERFIS_FUNCIONARIO) };
  }, [sessao, entrar, sair]);

  return <Ctx.Provider value={valor}>{children}</Ctx.Provider>;
}

export function useAuth() {
  const c = useContext(Ctx);
  if (!c) throw new Error('useAuth deve ser usado dentro de AuthProvider');
  return c;
}
