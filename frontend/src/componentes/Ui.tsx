import { useEffect, useRef, type ReactNode } from 'react';
import { rotulo } from '../utilitarios/formato';

export function Carregando({ texto = 'Carregando…' }: { texto?: string }) {
  return <div className="carregando" role="status" aria-live="polite">{texto}</div>;
}

export function Alerta({ tipo = 'info', children }: { tipo?: 'erro' | 'sucesso' | 'info' | 'aviso'; children: ReactNode }) {
  return <div className={`alerta alerta-${tipo}`} role={tipo === 'erro' ? 'alert' : 'status'}>{children}</div>;
}

export function Vazio({ children }: { children: ReactNode }) {
  return <div className="vazio">{children}</div>;
}

const CLASSE_STATUS: Record<string, string> = {
  ATIVO: '', APROVADA: '', APROVADO: '', ENTREGUE: '', RESOLVIDA: '', PUBLICADA: '', CONFIRMADO: '', CREDITO: '', IMPORTADA: '', NOVO: '', ATIVA: '',
  PENDENTE: 'selo-alerta', EM_REVISAO: 'selo-alerta', SOLICITADO: 'selo-alerta', ABERTA: 'selo-alerta', EM_ANALISE: 'selo-azul', EM_ANDAMENTO: 'selo-azul',
  MANUTENCAO: 'selo-alerta', INSCRITO: 'selo-azul', ANALISADA: 'selo-azul', ATUALIZAR: 'selo-azul', RASCUNHO: 'selo-neutro', ALTERADA: 'selo-alerta', SUSPENSA: 'selo-alerta',
  RECUSADA: 'selo-perigo', INATIVO: 'selo-perigo', CANCELADO: 'selo-neutro', CANCELADA: 'selo-neutro', INDEFERIDA: 'selo-perigo', ESTORNADA: 'selo-neutro',
  DEBITO: 'selo-neutro', ESTORNO: 'selo-alerta', EXPIRACAO: 'selo-neutro', INVALIDO: 'selo-perigo', CONFLITO: 'selo-alerta', IGNORAR: 'selo-neutro', BLOQUEADO: 'selo-perigo',
  ENCERRADA: 'selo-neutro', ARQUIVADA: 'selo-neutro', FALHOU: 'selo-perigo',
};

export function Status({ valor }: { valor?: string | null }) {
  if (!valor) return null;
  return <span className={`selo ${CLASSE_STATUS[valor] ?? ''}`}>{rotulo(valor)}</span>;
}

export function SeloDemo({ mostrar }: { mostrar?: boolean }) {
  return mostrar ? <span className="selo selo-demo" title="Dado fictício para demonstração">Demonstração</span> : null;
}

export function Paginacao({ pagina, totalPaginas, aoMudar }: { pagina: number; totalPaginas: number; aoMudar: (p: number) => void }) {
  if (totalPaginas <= 1) return null;
  return (
    <nav className="paginacao" aria-label="Paginação">
      <button className="botao botao-secundario botao-pequeno" disabled={pagina === 0} onClick={() => aoMudar(pagina - 1)}>Anterior</button>
      <span>Página {pagina + 1} de {totalPaginas}</span>
      <button className="botao botao-secundario botao-pequeno" disabled={pagina + 1 >= totalPaginas} onClick={() => aoMudar(pagina + 1)}>Próxima</button>
    </nav>
  );
}

export function Modal({ titulo, aberto, aoFechar, children, rodape }: { titulo: string; aberto: boolean; aoFechar: () => void; children: ReactNode; rodape?: ReactNode }) {
  const ref = useRef<HTMLDivElement>(null);
  const fechar = useRef(aoFechar);
  fechar.current = aoFechar;
  useEffect(() => {
    if (!aberto) return;
    const anterior = document.activeElement as HTMLElement | null;
    ref.current?.focus();
    const esc = (e: KeyboardEvent) => e.key === 'Escape' && fechar.current();
    document.addEventListener('keydown', esc);
    return () => {
      document.removeEventListener('keydown', esc);
      anterior?.focus?.();
    };
  }, [aberto]);
  if (!aberto) return null;
  return (
    <div className="modal-fundo" onMouseDown={(e) => e.target === e.currentTarget && aoFechar()}>
      <div className="modal" role="dialog" aria-modal="true" aria-label={titulo} tabIndex={-1} ref={ref}>
        <div className="modal-cabecalho">
          <h2>{titulo}</h2>
          <button className="fechar" onClick={aoFechar} aria-label="Fechar">×</button>
        </div>
        <div className="modal-corpo">{children}</div>
        {rodape && <div className="modal-rodape">{rodape}</div>}
      </div>
    </div>
  );
}

export function Confirmar({ aberto, titulo, mensagem, textoConfirmar = 'Confirmar', perigo, aoConfirmar, aoCancelar, children, ocupado }: {
  aberto: boolean; titulo: string; mensagem: ReactNode; textoConfirmar?: string; perigo?: boolean; ocupado?: boolean;
  aoConfirmar: () => void; aoCancelar: () => void; children?: ReactNode;
}) {
  return (
    <Modal titulo={titulo} aberto={aberto} aoFechar={aoCancelar}
      rodape={<>
        <button className="botao botao-secundario" onClick={aoCancelar}>Cancelar</button>
        <button className={`botao ${perigo ? 'botao-perigo' : ''}`} onClick={aoConfirmar} disabled={ocupado}>{ocupado ? 'Processando…' : textoConfirmar}</button>
      </>}>
      <div>{mensagem}</div>
      {children}
    </Modal>
  );
}

export function CabecalhoPagina({ titulo, descricao, foto, children }: { titulo: string; descricao?: string; foto?: string; children?: ReactNode }) {
  return (
    <section className={`cabecalho-pagina ${foto ? 'com-foto' : ''}`} style={foto ? { backgroundImage: `url(${foto})` } : undefined}>
      <div className="container">
        <h1>{titulo}</h1>
        {descricao && <p>{descricao}</p>}
        {children}
      </div>
    </section>
  );
}
