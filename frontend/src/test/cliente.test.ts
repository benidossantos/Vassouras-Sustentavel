import { describe, expect, it } from 'vitest';
import { api, ErroApi, lerSessao, salvarSessao } from '../api/cliente';
import { mockFetch } from './utilitarios';

describe('cliente da API', () => {
  it('converte respostas de erro em ErroApi com campos', async () => {
    mockFetch({ 'POST /api/auth/cadastro': { status: 400, body: { codigo: 'VALIDACAO', mensagem: 'Existem campos inválidos.', campos: { cpf: 'CPF inválido' } } } });
    await expect(api('/api/auth/cadastro', { metodo: 'POST', corpo: {} })).rejects.toMatchObject({ status: 400, codigo: 'VALIDACAO', campos: { cpf: 'CPF inválido' } });
  });

  it('renova o token automaticamente após 401 e repete a requisição', async () => {
    salvarSessao({ tokenAcesso: 'velho', refreshToken: 'r1', usuario: { id: 1, nome: 'A', email: 'a@a', tipo: 'CIDADAO', perfis: ['CIDADAO'], emailConfirmado: true } });
    let tentativas = 0;
    const { chamadas } = mockFetch({
      'GET /api/me': (_u, init) => {
        tentativas++;
        const auth = (init.headers as Record<string, string>).Authorization;
        return auth === 'Bearer novo' ? { body: { nome: 'A' } } : { status: 401, body: {} };
      },
      'POST /api/auth/renovar': { body: { tokenAcesso: 'novo', refreshToken: 'r2', usuario: { id: 1, nome: 'A', email: 'a@a', tipo: 'CIDADAO', perfis: ['CIDADAO'], emailConfirmado: true } } },
    });
    const r = await api<{ nome: string }>('/api/me');
    expect(r.nome).toBe('A');
    expect(tentativas).toBe(2);
    expect(lerSessao()?.refreshToken).toBe('r2');
    expect(chamadas.find((c) => c.url.pathname === '/api/auth/renovar')?.corpo).toEqual({ refreshToken: 'r1' });
  });

  it('encerra a sessão quando a renovação falha', async () => {
    salvarSessao({ tokenAcesso: 'x', refreshToken: 'r', usuario: { id: 1, nome: 'A', email: 'a@a', tipo: 'CIDADAO', perfis: [], emailConfirmado: true } });
    mockFetch({ 'GET /api/me': { status: 401, body: {} }, 'POST /api/auth/renovar': { status: 401, body: {} } });
    await expect(api('/api/me')).rejects.toBeInstanceOf(ErroApi);
    expect(lerSessao()).toBeNull();
  });

  it('remove parâmetros vazios da URL', async () => {
    const { chamadas } = mockFetch({ 'GET /api/publico/pontos': { body: [] } });
    await api('/api/publico/pontos', { params: { bairroId: '', materialId: 3, texto: undefined } });
    expect(chamadas[0].url.search).toBe('?materialId=3');
  });
});
