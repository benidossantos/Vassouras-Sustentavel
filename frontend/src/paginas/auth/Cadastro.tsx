import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { api, ErroApi } from '../../api/cliente';
import { useApi } from '../../hooks/useApi';
import type { Bairro } from '../../api/tipos';
import { Alerta } from '../../componentes/Ui';
import { cpfValido, emailValido, mascararCpf, mascararTelefone, senhaForte } from '../../utilitarios/formato';

interface Form { nome: string; cpf: string; email: string; telefone: string; senha: string; confirmacao: string; bairroId: string; endereco: string; aceiteTermos: boolean }

export function validarCadastro(f: Form) {
  const e: Partial<Record<keyof Form, string>> = {};
  if (f.nome.trim().length < 3) e.nome = 'Informe o nome completo.';
  if (!cpfValido(f.cpf)) e.cpf = 'CPF inválido.';
  if (!emailValido(f.email)) e.email = 'E-mail inválido.';
  if (f.telefone && f.telefone.replace(/\D/g, '').length < 10) e.telefone = 'Telefone inválido.';
  if (!senhaForte(f.senha)) e.senha = 'A senha deve ter de 8 a 72 caracteres, com letras e números.';
  if (f.senha !== f.confirmacao) e.confirmacao = 'As senhas não conferem.';
  if (!f.aceiteTermos) e.aceiteTermos = 'É necessário aceitar a política de privacidade.';
  return e;
}

export default function Cadastro() {
  const bairros = useApi<Bairro[]>('/api/publico/bairros');
  const [f, setF] = useState<Form>({ nome: '', cpf: '', email: '', telefone: '', senha: '', confirmacao: '', bairroId: '', endereco: '', aceiteTermos: false });
  const [erros, setErros] = useState<Partial<Record<keyof Form, string>>>({});
  const [erro, setErro] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState<string | null>(null);
  const [ocupado, setOcupado] = useState(false);
  const set = <K extends keyof Form>(k: K, v: Form[K]) => setF((x) => ({ ...x, [k]: v }));

  const enviar = async (e: FormEvent) => {
    e.preventDefault();
    setErro(null);
    const v = validarCadastro(f);
    setErros(v);
    if (Object.keys(v).length) return;
    setOcupado(true);
    try {
      const r = await api<{ mensagem: string }>('/api/auth/cadastro', {
        metodo: 'POST',
        corpo: { nome: f.nome.trim(), cpf: f.cpf, email: f.email.trim(), telefone: f.telefone, senha: f.senha, bairroId: f.bairroId ? Number(f.bairroId) : null, endereco: f.endereco, aceiteTermos: f.aceiteTermos },
      });
      setSucesso(r.mensagem);
    } catch (e) {
      if (e instanceof ErroApi && e.campos) setErros(e.campos as Partial<Record<keyof Form, string>>);
      setErro((e as Error).message);
    } finally {
      setOcupado(false);
    }
  };

  if (sucesso) {
    return (
      <div className="container conteudo-pagina" style={{ maxWidth: 560 }}>
        <div className="cartao centro">
          <h1 style={{ fontSize: '1.6rem' }}>Confirme seu e-mail</h1>
          <Alerta tipo="sucesso">{sucesso}</Alerta>
          <p className="texto-suave">Abra a mensagem enviada para <strong>{f.email}</strong> e clique no link para ativar a conta. Verifique também a caixa de spam.</p>
          <Link to="/entrar" className="botao">Ir para o login</Link>
        </div>
      </div>
    );
  }

  const campo = (k: keyof Form, rotulo: string, props: React.InputHTMLAttributes<HTMLInputElement> = {}, ajuda?: string) => (
    <div className="campo">
      <label htmlFor={`c-${k}`}>{rotulo}</label>
      <input id={`c-${k}`} value={f[k] as string} aria-invalid={!!erros[k]} aria-describedby={erros[k] ? `e-${k}` : undefined}
        onChange={(e) => set(k, (k === 'cpf' ? mascararCpf(e.target.value) : k === 'telefone' ? mascararTelefone(e.target.value) : e.target.value) as never)} {...props} />
      {ajuda && <span className="ajuda">{ajuda}</span>}
      {erros[k] && <span className="erro-campo" id={`e-${k}`}>{erros[k]}</span>}
    </div>
  );

  return (
    <div className="container conteudo-pagina" style={{ maxWidth: 760 }}>
      <div className="cartao">
        <h1 style={{ fontSize: '1.7rem' }}>Criar conta de cidadão</h1>
        <p className="texto-suave">O cadastro é gratuito. Consultas a locais de descarte e programação da coleta não exigem conta.</p>
        {erro && <Alerta tipo="erro">{erro}</Alerta>}
        <form onSubmit={enviar} noValidate>
          {campo('nome', 'Nome completo *', { autoComplete: 'name' })}
          <div className="form-grade">
            {campo('cpf', 'CPF *', { inputMode: 'numeric', placeholder: '000.000.000-00' }, 'Armazenado de forma cifrada; usado apenas para evitar contas duplicadas.')}
            {campo('telefone', 'Telefone', { inputMode: 'tel', autoComplete: 'tel', placeholder: '(24) 99999-9999' })}
          </div>
          {campo('email', 'E-mail *', { type: 'email', autoComplete: 'email' })}
          <div className="form-grade">
            {campo('senha', 'Senha *', { type: 'password', autoComplete: 'new-password' }, 'Mínimo de 8 caracteres, com letras e números.')}
            {campo('confirmacao', 'Confirme a senha *', { type: 'password', autoComplete: 'new-password' })}
          </div>
          <div className="form-grade">
            <div className="campo">
              <label htmlFor="c-bairro">Bairro</label>
              <select id="c-bairro" value={f.bairroId} onChange={(e) => set('bairroId', e.target.value)}>
                <option value="">Selecione</option>
                {(bairros.dados ?? []).map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}
              </select>
            </div>
            {campo('endereco', 'Endereço (opcional)', { autoComplete: 'street-address' }, 'Necessário apenas para solicitações de recolhimento.')}
          </div>
          <div className="campo-check">
            <input id="c-aceite" type="checkbox" checked={f.aceiteTermos} onChange={(e) => set('aceiteTermos', e.target.checked)} aria-invalid={!!erros.aceiteTermos} />
            <label htmlFor="c-aceite">Li e aceito a <Link to="/privacidade" target="_blank">política de privacidade</Link> e os <Link to="/termos" target="_blank">termos de uso</Link>.</label>
          </div>
          {erros.aceiteTermos && <p className="erro-campo">{erros.aceiteTermos}</p>}
          <button className="botao" type="submit" disabled={ocupado}>{ocupado ? 'Enviando…' : 'Criar conta'}</button>
        </form>
      </div>
    </div>
  );
}
