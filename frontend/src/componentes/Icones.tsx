// Ícones SVG simples (inline, sem dependências externas).
type P = { titulo?: string };
const base = (titulo: string | undefined, d: React.ReactNode) => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden={titulo ? undefined : true} role={titulo ? 'img' : undefined}>
    {titulo && <title>{titulo}</title>}
    {d}
  </svg>
);
export const IconeBusca = ({ titulo }: P) => base(titulo, <><circle cx="11" cy="11" r="7" /><path d="M20 20l-3.5-3.5" /></>);
export const IconeMapa = ({ titulo }: P) => base(titulo, <><path d="M12 21s-7-6.2-7-12a7 7 0 0 1 14 0c0 5.8-7 12-7 12z" /><circle cx="12" cy="9" r="2.5" /></>);
export const IconeCaminhao = ({ titulo }: P) => base(titulo, <><path d="M3 7h11v9H3zM14 10h4l3 3v3h-7z" /><circle cx="7" cy="17.5" r="1.8" /><circle cx="17" cy="17.5" r="1.8" /></>);
export const IconeQr = ({ titulo }: P) => base(titulo, <><path d="M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4z" /><path d="M14 14h2v2h-2zM18 14h2M14 18h2M18 18h2v2" /></>);
export const IconeEstrela = ({ titulo }: P) => base(titulo, <path d="M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z" />);
export const IconeMegafone = ({ titulo }: P) => base(titulo, <><path d="M3 11v2a1 1 0 0 0 1 1h2l5 4V6L6 10H4a1 1 0 0 0-1 1z" /><path d="M15 9a4 4 0 0 1 0 6M18 6a8 8 0 0 1 0 12" /></>);
export const IconeFolha = ({ titulo }: P) => base(titulo, <><path d="M5 19c0-8 6-14 15-14 0 9-6 15-14 15" /><path d="M5 19l8-8" /></>);
export const IconeReciclar = ({ titulo }: P) => base(titulo, <><path d="M7 19H4.5a1.5 1.5 0 0 1-1.3-2.3L5 13.5M11 19h8.5a1.5 1.5 0 0 0 1.3-2.3L19 13.5" /><path d="M9.5 6l1.2-2a1.5 1.5 0 0 1 2.6 0L16 8.5M5 13.5l-1-3 3 .5M19 13.5l1-3-3 .5M14 19l-2 2M14 19l-2-2" /></>);
export const IconeUsuario = ({ titulo }: P) => base(titulo, <><circle cx="12" cy="8" r="4" /><path d="M4 21a8 8 0 0 1 16 0" /></>);
export const IconeMenu = ({ titulo }: P) => base(titulo, <path d="M4 6h16M4 12h16M4 18h16" />);
export const IconeLocal = ({ titulo }: P) => base(titulo, <><circle cx="12" cy="12" r="3" /><path d="M12 2v3M12 19v3M2 12h3M19 12h3" /><circle cx="12" cy="12" r="7" /></>);
