import { lazy, Suspense, useEffect } from 'react';
import { Outlet, Route, Routes, useLocation } from 'react-router-dom';
import { Cabecalho } from './componentes/Cabecalho';
import { Rodape } from './componentes/Rodape';
import { RotaProtegida } from './componentes/Rotas';
import { Carregando } from './componentes/Ui';
import { PERFIS_FUNCIONARIO } from './auth/AuthContext';
import Home from './paginas/publico/Home';
import OndeDescartar from './paginas/publico/OndeDescartar';
import Mapa from './paginas/publico/Mapa';
import PontoDetalhe from './paginas/publico/PontoDetalhe';
import ColetaSeletiva from './paginas/publico/ColetaSeletiva';
import { NoticiaDetalhe, Noticias } from './paginas/publico/Noticias';
import { CampanhaDetalhe, Campanhas } from './paginas/publico/Campanhas';
import RecompensasPublica from './paginas/publico/Recompensas';
import { AcessoNegado, Contato, Creditos, NaoEncontrado, Privacidade, Termos } from './paginas/publico/Institucional';
import Entrar from './paginas/auth/Entrar';
import Cadastro from './paginas/auth/Cadastro';
import { ConfirmarEmail, EsqueciSenha, RedefinirSenha } from './paginas/auth/Recuperacao';

const MinhaConta = lazy(() => import('./paginas/cidadao/MinhaConta'));
const RegistrarEntrega = lazy(() => import('./paginas/cidadao/RegistrarEntrega'));
const AdminLayout = lazy(() => import('./paginas/admin/AdminLayout'));
const Dashboard = lazy(() => import('./paginas/admin/Dashboard'));
const Entregas = lazy(() => import('./paginas/admin/Entregas'));
const Coleta = lazy(() => import('./paginas/admin/Coleta'));
const Pontuacao = lazy(() => import('./paginas/admin/Pontuacao'));
const Conteudo = lazy(() => import('./paginas/admin/Conteudo'));
const Solicitacoes = lazy(() => import('./paginas/admin/Solicitacoes'));
const Relatorios = lazy(() => import('./paginas/admin/Relatorios'));
const Importacao = lazy(() => import('./paginas/admin/Importacao'));
const Sistema = lazy(() => import('./paginas/admin/Sistema'));
const Materiais = lazy(() => import('./paginas/admin/Cadastros').then((m) => ({ default: m.Materiais })));
const Bairros = lazy(() => import('./paginas/admin/Cadastros').then((m) => ({ default: m.Bairros })));
const Pontos = lazy(() => import('./paginas/admin/Cadastros').then((m) => ({ default: m.Pontos })));
const Cidadaos = lazy(() => import('./paginas/admin/Usuarios').then((m) => ({ default: m.Cidadaos })));
const Funcionarios = lazy(() => import('./paginas/admin/Usuarios').then((m) => ({ default: m.Funcionarios })));

function RolarAoTopo() {
  const { pathname } = useLocation();
  useEffect(() => {
    window.scrollTo(0, 0);
  }, [pathname]);
  return null;
}

function LayoutPublico() {
  return (
    <>
      <Cabecalho />
      <main id="conteudo"><Suspense fallback={<div className="container"><Carregando /></div>}><Outlet /></Suspense></main>
      <Rodape />
    </>
  );
}

const T = ['ADMIN', 'GESTOR_AMBIENTAL', 'OPERADOR_COLETA', 'FISCAL', 'GESTOR_CAMPANHAS'];

export default function App() {
  return (
    <>
      <RolarAoTopo />
      <Routes>
        <Route element={<LayoutPublico />}>
          <Route index element={<Home />} />
          <Route path="onde-descartar" element={<OndeDescartar />} />
          <Route path="mapa" element={<Mapa />} />
          <Route path="pontos/:id" element={<PontoDetalhe />} />
          <Route path="coleta-seletiva" element={<ColetaSeletiva />} />
          <Route path="noticias" element={<Noticias />} />
          <Route path="noticias/:slug" element={<NoticiaDetalhe />} />
          <Route path="campanhas" element={<Campanhas />} />
          <Route path="campanhas/:slug" element={<CampanhaDetalhe />} />
          <Route path="recompensas" element={<RecompensasPublica />} />
          <Route path="privacidade" element={<Privacidade />} />
          <Route path="termos" element={<Termos />} />
          <Route path="contato" element={<Contato />} />
          <Route path="creditos" element={<Creditos />} />
          <Route path="entrar" element={<Entrar />} />
          <Route path="cadastro" element={<Cadastro />} />
          <Route path="confirmar-email" element={<ConfirmarEmail />} />
          <Route path="esqueci-senha" element={<EsqueciSenha />} />
          <Route path="redefinir-senha" element={<RedefinirSenha />} />
          <Route path="acesso-negado" element={<AcessoNegado />} />
          <Route path="registrar-entrega" element={<RotaProtegida perfis={['CIDADAO']}><RegistrarEntrega /></RotaProtegida>} />
          <Route path="minha-conta/*" element={<RotaProtegida perfis={['CIDADAO']}><MinhaConta /></RotaProtegida>} />
          <Route path="*" element={<NaoEncontrado />} />
        </Route>
        <Route path="admin" element={<RotaProtegida perfis={PERFIS_FUNCIONARIO}><Suspense fallback={<Carregando />}><AdminLayout /></Suspense></RotaProtegida>}>
          <Route index element={<Dashboard />} />
          <Route path="entregas" element={<RotaProtegida perfis={['ADMIN', 'GESTOR_AMBIENTAL', 'FISCAL']}><Entregas /></RotaProtegida>} />
          <Route path="solicitacoes" element={<RotaProtegida perfis={['ADMIN', 'GESTOR_AMBIENTAL', 'FISCAL', 'OPERADOR_COLETA']}><Solicitacoes /></RotaProtegida>} />
          <Route path="coleta" element={<RotaProtegida perfis={['ADMIN', 'GESTOR_AMBIENTAL', 'OPERADOR_COLETA']}><Coleta /></RotaProtegida>} />
          <Route path="pontos" element={<Pontos />} />
          <Route path="materiais" element={<Materiais />} />
          <Route path="bairros" element={<Bairros />} />
          <Route path="importacao" element={<RotaProtegida perfis={['ADMIN', 'GESTOR_AMBIENTAL']}><Importacao /></RotaProtegida>} />
          <Route path="pontuacao" element={<RotaProtegida perfis={['ADMIN', 'GESTOR_AMBIENTAL', 'FISCAL']}><Pontuacao /></RotaProtegida>} />
          <Route path="conteudo" element={<RotaProtegida perfis={['ADMIN', 'GESTOR_CAMPANHAS', 'GESTOR_AMBIENTAL']}><Conteudo /></RotaProtegida>} />
          <Route path="cidadaos" element={<RotaProtegida perfis={['ADMIN', 'GESTOR_AMBIENTAL']}><Cidadaos /></RotaProtegida>} />
          <Route path="funcionarios" element={<RotaProtegida perfis={['ADMIN']}><Funcionarios /></RotaProtegida>} />
          <Route path="relatorios" element={<RotaProtegida perfis={T}><Relatorios /></RotaProtegida>} />
          <Route path="sistema" element={<RotaProtegida perfis={['ADMIN']}><Sistema /></RotaProtegida>} />
        </Route>
      </Routes>
    </>
  );
}
