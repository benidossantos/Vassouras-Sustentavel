import { useState, type FormEvent } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth, PERFIS_FUNCIONARIO } from '../../auth/AuthContext';
import { api, ErroApi } from '../../api/cliente';
import { Alerta } from '../../componentes/Ui';
import { emailValido } from '../../utilitarios/formato';

export default function Entrar() {
  const { entrar } = useAuth();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const [email, setEmail] = useState('');
  const [senha, setSenha] = useState('');
  const [erro, setErro] = useState<string | null>(null);
  const [codigo, setCodigo] = useState<string | null>(null);
  const [aviso, setAviso] = useState<string | null>(null);
  const [ocupado, setOcupado] = useState(false);

  const enviar = async (e: FormEvent) => {
    e.preventDefault();
    setErro(null);
    setAviso(null);
    if (!emailValido(email)) return setErro('Informe um e-mail válido.');
    if (!senha) return setErro('Informe a senha.');
    setOcupado(true);
    try {
      const u = await entrar(email.trim(), senha);
      const voltar = params.get('voltar');
      const funcionario = u.perfis.some((p) => PERFIS_FUNCIONARIO.includes(p));
      navigate(voltar && voltar.startsWith('/') ? voltar : funcionario ? '/admin' : '/minha-conta');
    } catch (e) {
      setErro((e as Error).message);
      setCodigo(e instanceof ErroApi ? e.codigo : null);
    } finally {
      setOcupado(false);
    }
  };

  const reenviar = async () => {
    await api('/api/auth/reenviar-confirmacao', { metodo: 'POST', corpo: { email } }).catch(() => undefined);
    setAviso('Se houver cadastro pendente, enviamos um novo link de confirmação.');
  };

  return (
    <div className="container conteudo-pagina" style={{ maxWidth: 480 }}>
      <div className="cartao">
        <h1 style={{ fontSize: '1.7rem' }}>Entrar</h1>
        <p className="texto-suave">Acesse sua conta para registrar entregas, acompanhar seus pontos e solicitações.</p>
        {erro && <Alerta tipo="erro">{erro} {codigo === 'EMAIL_NAO_CONFIRMADO' && <button className="botao-link" onClick={reenviar}>Reenviar link</button>}</Alerta>}
        {aviso && <Alerta tipo="sucesso">{aviso}</Alerta>}
        <form onSubmit={enviar} noValidate>
          <div className="campo">
            <label htmlFor="email">E-mail</label>
            <input id="email" type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
          </div>
          <div className="campo">
            <label htmlFor="senha">Senha</label>
            <input id="senha" type="password" autoComplete="current-password" value={senha} onChange={(e) => setSenha(e.target.value)} required />
          </div>
          <button className="botao" type="submit" disabled={ocupado} style={{ width: '100%' }}>{ocupado ? 'Entrando…' : 'Entrar'}</button>
        </form>
        <div className="linha-entre" style={{ marginTop: 16 }}>
          <Link to="/esqueci-senha">Esqueci minha senha</Link>
          <Link to="/cadastro">Criar conta</Link>
        </div>
      </div>
    </div>
  );
}
