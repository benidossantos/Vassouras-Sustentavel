import { describe, expect, it } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import Entrar from '../paginas/auth/Entrar';
import Cadastro, { validarCadastro } from '../paginas/auth/Cadastro';
import { lerSessao } from '../api/cliente';
import { mockFetch, renderizar } from './utilitarios';

const usuario = (perfis: string[], tipo = 'CIDADAO') => ({ tokenAcesso: 't', refreshToken: 'r', expiraEmSegundos: 1800, usuario: { id: 1, nome: 'Maria', email: 'm@t.local', tipo, perfis, emailConfirmado: true } });

describe('login', () => {
  it('valida campos antes de enviar', async () => {
    const { fn } = mockFetch({});
    renderizar(<Entrar />, { rota: '/x' });
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }));
    expect(await screen.findByText('Informe um e-mail válido.')).toBeInTheDocument();
    expect(fn).not.toHaveBeenCalled();
  });

  it('cidadão entra e vai para a área do cidadão', async () => {
    mockFetch({ 'POST /api/auth/login': { body: usuario(['CIDADAO']) } });
    renderizar(<Entrar />, { rota: '/x' });
    await userEvent.type(screen.getByLabelText('E-mail'), 'm@t.local');
    await userEvent.type(screen.getByLabelText('Senha'), 'Senha123');
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }));
    expect(await screen.findByText('Área do cidadão')).toBeInTheDocument();
    expect(lerSessao()?.usuario.nome).toBe('Maria');
  });

  it('funcionário é direcionado ao painel', async () => {
    mockFetch({ 'POST /api/auth/login': { body: usuario(['FISCAL'], 'FUNCIONARIO') } });
    renderizar(<Entrar />, { rota: '/x' });
    await userEvent.type(screen.getByLabelText('E-mail'), 'f@p.local');
    await userEvent.type(screen.getByLabelText('Senha'), 'Senha123');
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }));
    expect(await screen.findByText('Painel administrativo')).toBeInTheDocument();
  });

  it('exibe erro de e-mail não confirmado com opção de reenvio', async () => {
    mockFetch({ 'POST /api/auth/login': { status: 401, body: { codigo: 'EMAIL_NAO_CONFIRMADO', mensagem: 'Confirme seu e-mail antes de entrar.' } } });
    renderizar(<Entrar />, { rota: '/x' });
    await userEvent.type(screen.getByLabelText('E-mail'), 'm@t.local');
    await userEvent.type(screen.getByLabelText('Senha'), 'x');
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }));
    expect(await screen.findByText(/Confirme seu e-mail/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reenviar link' })).toBeInTheDocument();
  });
});

describe('cadastro', () => {
  it('regras de validação do formulário', () => {
    const e = validarCadastro({ nome: 'A', cpf: '111.111.111-11', email: 'x', telefone: '12', senha: 'abc', confirmacao: 'abd', bairroId: '', endereco: '', aceiteTermos: false });
    expect(Object.keys(e).sort()).toEqual(['aceiteTermos', 'confirmacao', 'cpf', 'email', 'nome', 'senha', 'telefone']);
  });

  it('envia cadastro válido e mostra confirmação de e-mail', async () => {
    const { chamadas } = mockFetch({ 'GET /api/publico/bairros': { body: [{ id: 1, codigo: 'C', nome: 'Centro', zona: 'URBANA', ativo: true }] }, 'POST /api/auth/cadastro': { status: 201, body: { mensagem: 'Cadastro realizado!' } } });
    renderizar(<Cadastro />, { rota: '/cadastro' });
    await userEvent.type(screen.getByLabelText('Nome completo *'), 'Maria da Silva');
    await userEvent.type(screen.getByLabelText('CPF *'), '52998224725');
    expect(screen.getByLabelText('CPF *')).toHaveValue('529.982.247-25');
    await userEvent.type(screen.getByLabelText('E-mail *'), 'maria@teste.local');
    await userEvent.type(screen.getByLabelText('Senha *'), 'Senha1234');
    await userEvent.type(screen.getByLabelText('Confirme a senha *'), 'Senha1234');
    await userEvent.click(screen.getByLabelText(/Li e aceito/));
    await userEvent.click(screen.getByRole('button', { name: 'Criar conta' }));
    expect(await screen.findByText('Confirme seu e-mail')).toBeInTheDocument();
    const envio = chamadas.find((c) => c.url.pathname === '/api/auth/cadastro');
    expect(envio?.corpo).toMatchObject({ cpf: '529.982.247-25', email: 'maria@teste.local', aceiteTermos: true });
  });

  it('mostra erros de CPF inválido sem chamar a API', async () => {
    const { chamadas } = mockFetch({ 'GET /api/publico/bairros': { body: [] } });
    renderizar(<Cadastro />, { rota: '/cadastro' });
    await userEvent.type(screen.getByLabelText('CPF *'), '11111111111');
    await userEvent.click(screen.getByRole('button', { name: 'Criar conta' }));
    expect(await screen.findByText('CPF inválido.')).toBeInTheDocument();
    await waitFor(() => expect(chamadas.some((c) => c.url.pathname === '/api/auth/cadastro')).toBe(false));
  });
});
