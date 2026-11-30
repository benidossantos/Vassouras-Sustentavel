import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../../api/cliente';
import { Alerta, Carregando } from '../../componentes/Ui';
import { emailValido, senhaForte } from '../../utilitarios/formato';

export function ConfirmarEmail() {
  const [params] = useSearchParams();
  const [estado, setEstado] = useState<'carregando' | 'ok' | 'erro'>('carregando');
  const [msg, setMsg] = useState('');
  const feito = useRef(false);
  useEffect(() => {
    if (feito.current) return;
    feito.current = true;
    const token = params.get('token');
    if (!token) { setEstado('erro'); setMsg('Link inválido.'); return; }
    api<{ mensagem: string }>('/api/auth/confirmar-email', { metodo: 'POST', corpo: { token } })
      .then((r) => { setEstado('ok'); setMsg(r.mensagem); })
      .catch((e) => { setEstado('erro'); setMsg(e.message); });
  }, [params]);
  return (
    <div className="container conteudo-pagina" style={{ maxWidth: 520 }}>
      <div className="cartao centro">
        <h1 style={{ fontSize: '1.6rem' }}>Confirmação de e-mail</h1>
        {estado === 'carregando' ? <Carregando texto="Confirmando…" /> : <Alerta tipo={estado === 'ok' ? 'sucesso' : 'erro'}>{msg}</Alerta>}
        <Link to="/entrar" className="botao">Entrar</Link>
      </div>
    </div>
  );
}

export function EsqueciSenha() {
  const [email, setEmail] = useState('');
  const [msg, setMsg] = useState<string | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const enviar = async (e: FormEvent) => {
    e.preventDefault();
    if (!emailValido(email)) return setErro('Informe um e-mail válido.');
    setErro(null);
    try {
      const r = await api<{ mensagem: string }>('/api/auth/esqueci-senha', { metodo: 'POST', corpo: { email } });
      setMsg(r.mensagem);
    } catch (e) {
      setErro((e as Error).message);
    }
  };
  return (
    <div className="container conteudo-pagina" style={{ maxWidth: 480 }}>
      <div className="cartao">
        <h1 style={{ fontSize: '1.6rem' }}>Recuperar senha</h1>
        <p className="texto-suave">Informe o e-mail cadastrado. Enviaremos um link válido por 1 hora.</p>
        {msg && <Alerta tipo="sucesso">{msg}</Alerta>}
        {erro && <Alerta tipo="erro">{erro}</Alerta>}
        <form onSubmit={enviar} noValidate>
          <div className="campo"><label htmlFor="r-email">E-mail</label><input id="r-email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} /></div>
          <button className="botao" type="submit">Enviar link</button>
        </form>
      </div>
    </div>
  );
}

export function RedefinirSenha() {
  const [params] = useSearchParams();
  const [senha, setSenha] = useState('');
  const [conf, setConf] = useState('');
  const [msg, setMsg] = useState<string | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const enviar = async (e: FormEvent) => {
    e.preventDefault();
    if (!senhaForte(senha)) return setErro('A senha deve ter de 8 a 72 caracteres, com letras e números.');
    if (senha !== conf) return setErro('As senhas não conferem.');
    setErro(null);
    try {
      const r = await api<{ mensagem: string }>('/api/auth/redefinir-senha', { metodo: 'POST', corpo: { token: params.get('token'), novaSenha: senha } });
      setMsg(r.mensagem);
    } catch (e) {
      setErro((e as Error).message);
    }
  };
  return (
    <div className="container conteudo-pagina" style={{ maxWidth: 480 }}>
      <div className="cartao">
        <h1 style={{ fontSize: '1.6rem' }}>Definir nova senha</h1>
        {msg ? <><Alerta tipo="sucesso">{msg}</Alerta><Link to="/entrar" className="botao">Entrar</Link></> : (
          <form onSubmit={enviar} noValidate>
            {erro && <Alerta tipo="erro">{erro}</Alerta>}
            <div className="campo"><label htmlFor="n-senha">Nova senha</label><input id="n-senha" type="password" autoComplete="new-password" value={senha} onChange={(e) => setSenha(e.target.value)} /></div>
            <div className="campo"><label htmlFor="n-conf">Confirme a nova senha</label><input id="n-conf" type="password" autoComplete="new-password" value={conf} onChange={(e) => setConf(e.target.value)} /></div>
            <button className="botao" type="submit">Salvar</button>
          </form>
        )}
      </div>
    </div>
  );
}
