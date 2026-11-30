import { useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext';
import { IconeMenu } from '../../componentes/Icones';
import { rotulo } from '../../utilitarios/formato';

export const MENU_ADMIN: { grupo: string; itens: { to: string; texto: string; perfis: string[] }[] }[] = [
  { grupo: 'Visão geral', itens: [
    { to: '/admin', texto: 'Dashboard', perfis: ['ADMIN', 'GESTOR_AMBIENTAL', 'OPERADOR_COLETA', 'FISCAL', 'GESTOR_CAMPANHAS'] },
    { to: '/admin/relatorios', texto: 'Relatórios e exportação', perfis: ['ADMIN', 'GESTOR_AMBIENTAL', 'OPERADOR_COLETA', 'FISCAL', 'GESTOR_CAMPANHAS'] },
  ] },
  { grupo: 'Operação', itens: [
    { to: '/admin/entregas', texto: 'Entregas e validações', perfis: ['ADMIN', 'GESTOR_AMBIENTAL', 'FISCAL'] },
    { to: '/admin/solicitacoes', texto: 'Solicitações', perfis: ['ADMIN', 'GESTOR_AMBIENTAL', 'FISCAL', 'OPERADOR_COLETA'] },
    { to: '/admin/coleta', texto: 'Coleta seletiva', perfis: ['ADMIN', 'GESTOR_AMBIENTAL', 'OPERADOR_COLETA'] },
  ] },
  { grupo: 'Cadastros', itens: [
    { to: '/admin/pontos', texto: 'Pontos de entrega', perfis: ['ADMIN', 'GESTOR_AMBIENTAL', 'OPERADOR_COLETA', 'FISCAL', 'GESTOR_CAMPANHAS'] },
    { to: '/admin/materiais', texto: 'Materiais', perfis: ['ADMIN', 'GESTOR_AMBIENTAL', 'OPERADOR_COLETA', 'FISCAL', 'GESTOR_CAMPANHAS'] },
    { to: '/admin/bairros', texto: 'Bairros', perfis: ['ADMIN', 'GESTOR_AMBIENTAL', 'OPERADOR_COLETA', 'FISCAL', 'GESTOR_CAMPANHAS'] },
    { to: '/admin/importacao', texto: 'Importação de planilhas', perfis: ['ADMIN', 'GESTOR_AMBIENTAL'] },
  ] },
  { grupo: 'Participação', itens: [
    { to: '/admin/pontuacao', texto: 'Pontos e recompensas', perfis: ['ADMIN', 'GESTOR_AMBIENTAL', 'FISCAL'] },
    { to: '/admin/conteudo', texto: 'Notícias e campanhas', perfis: ['ADMIN', 'GESTOR_CAMPANHAS', 'GESTOR_AMBIENTAL'] },
    { to: '/admin/cidadaos', texto: 'Cidadãos', perfis: ['ADMIN', 'GESTOR_AMBIENTAL'] },
  ] },
  { grupo: 'Administração', itens: [
    { to: '/admin/funcionarios', texto: 'Funcionários e permissões', perfis: ['ADMIN'] },
    { to: '/admin/sistema', texto: 'Auditoria e backup', perfis: ['ADMIN'] },
  ] },
];

export default function AdminLayout() {
  const { usuario, temPerfil, sair } = useAuth();
  const navigate = useNavigate();
  const [aberto, setAberto] = useState(false);
  return (
    <div className="admin">
      <aside className={`admin-menu ${aberto ? 'aberto' : ''}`} aria-label="Menu administrativo">
        <Link to="/admin" className="marca">
          <img src="/icons/icone.svg" alt="" width={40} height={40} />
          <span className="nome">Vassouras Sustentável<small>Painel da Prefeitura</small></span>
        </Link>
        <nav onClick={() => setAberto(false)}>
          {MENU_ADMIN.map((g) => {
            const itens = g.itens.filter((i) => temPerfil(...i.perfis));
            if (!itens.length) return null;
            return (
              <div key={g.grupo} style={{ display: 'contents' }}>
                <span className="grupo">{g.grupo}</span>
                {itens.map((i) => <NavLink key={i.to} to={i.to} end={i.to === '/admin'}>{i.texto}</NavLink>)}
              </div>
            );
          })}
          <span className="grupo">Site</span>
          <Link to="/">Ver site público</Link>
        </nav>
      </aside>
      <div className="admin-conteudo">
        <header className="admin-topo">
          <button className="botao botao-secundario botao-pequeno admin-menu-botao" onClick={() => setAberto(!aberto)} aria-label="Abrir menu"><span style={{ width: 20, display: 'inline-flex' }}><IconeMenu /></span></button>
          <span className="texto-suave" style={{ fontSize: '0.9rem' }}>{usuario?.nome} · {usuario?.perfis.map(rotulo).join(', ')}</span>
          <button className="botao botao-secundario botao-pequeno" onClick={async () => { await sair(); navigate('/entrar'); }}>Sair</button>
        </header>
        <main className="admin-principal" id="conteudo">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
