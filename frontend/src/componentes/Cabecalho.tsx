import { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { IconeMenu } from './Icones';

export function Marca({ claro }: { claro?: boolean }) {
  return (
    <Link to="/" className="marca" aria-label="Vassouras Sustentável - página inicial">
      <img src="/icons/icone.svg" alt="" width={44} height={44} />
      <span className="nome" style={claro ? { color: '#fff' } : undefined}>
        Vassouras Sustentável
        <small>Prefeitura de Vassouras · RJ</small>
      </span>
    </Link>
  );
}

export function Cabecalho() {
  const [aberto, setAberto] = useState(false);
  const { usuario, ehFuncionario, sair } = useAuth();
  const navigate = useNavigate();
  const fechar = () => setAberto(false);
  return (
    <header className="cabecalho">
      <a href="#conteudo" className="pular-conteudo">Pular para o conteúdo</a>
      <div className="barra-gov">
        <div className="container">
          <span>Plataforma municipal de coleta seletiva e educação ambiental</span>
          <span className="oculto-movel"><a href="https://www.vassouras.rj.gov.br/" target="_blank" rel="noopener noreferrer">Portal da Prefeitura</a></span>
        </div>
      </div>
      <div className="container principal">
        <Marca />
        <button className="menu-movel" aria-expanded={aberto} aria-controls="menu-principal" onClick={() => setAberto(!aberto)}>
          <span style={{ width: 22, height: 22, display: 'inline-flex' }}><IconeMenu /></span>
          <span className="sr-only">Menu</span>
        </button>
        <nav id="menu-principal" className={`nav ${aberto ? 'aberto' : ''}`} aria-label="Principal" onClick={fechar}>
          <NavLink to="/onde-descartar">Onde descartar?</NavLink>
          <NavLink to="/mapa">Mapa</NavLink>
          <NavLink to="/coleta-seletiva">Coleta seletiva</NavLink>
          <NavLink to="/recompensas">Recompensas</NavLink>
          <NavLink to="/noticias">Notícias</NavLink>
          <NavLink to="/campanhas">Campanhas</NavLink>
          {usuario ? (
            <>
              {ehFuncionario ? <NavLink to="/admin">Painel</NavLink> : <NavLink to="/minha-conta">Minha conta</NavLink>}
              <button className="botao botao-secundario botao-pequeno" onClick={async () => { await sair(); navigate('/'); }}>Sair</button>
            </>
          ) : (
            <>
              <NavLink to="/entrar">Entrar</NavLink>
              <Link to="/cadastro" className="botao botao-pequeno" style={{ color: '#fff' }}>Cadastre-se</Link>
            </>
          )}
        </nav>
      </div>
    </header>
  );
}
