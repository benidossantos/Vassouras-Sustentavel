import { createContext, useCallback, useContext, useState, type ReactNode } from 'react';

interface Toast { id: number; texto: string; erro?: boolean }
const Ctx = createContext<(texto: string, erro?: boolean) => void>(() => {});

export function ToastProvider({ children }: { children: ReactNode }) {
  const [itens, setItens] = useState<Toast[]>([]);
  const mostrar = useCallback((texto: string, erro?: boolean) => {
    const id = Date.now() + Math.random();
    setItens((l) => [...l, { id, texto, erro }]);
    setTimeout(() => setItens((l) => l.filter((t) => t.id !== id)), 5000);
  }, []);
  return (
    <Ctx.Provider value={mostrar}>
      {children}
      <div className="toast-area" aria-live="polite">
        {itens.map((t) => <div key={t.id} className={`toast ${t.erro ? 'erro' : ''}`}>{t.texto}</div>)}
      </div>
    </Ctx.Provider>
  );
}

export const useToast = () => useContext(Ctx);
