import type { ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

export function RotaProtegida({ children, perfis }: { children: ReactNode; perfis?: string[] }) {
  const { usuario, temPerfil } = useAuth();
  const loc = useLocation();
  if (!usuario) return <Navigate to={`/entrar?voltar=${encodeURIComponent(loc.pathname + loc.search)}`} replace />;
  if (perfis && !temPerfil(...perfis)) return <Navigate to="/acesso-negado" replace />;
  return <>{children}</>;
}
