import { describe, expect, it } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AuthProvider } from '../auth/AuthContext';
import { ToastProvider } from '../componentes/Toast';
import { RotaProtegida } from '../componentes/Rotas';
import AdminLayout from '../paginas/admin/AdminLayout';
import { Crud, normalizar, validarObrigatorios, type CampoForm } from '../paginas/admin/Crud';
import { logar, mockFetch, renderizar } from './utilitarios';

describe('rotas protegidas', () => {
  it('redireciona visitante para o login', () => {
    renderizar(<RotaProtegida><div>Conteúdo restrito</div></RotaProtegida>, { rota: '/minha-conta-x' });
    expect(screen.getByText('Tela de login')).toBeInTheDocument();
  });

  it('bloqueia perfil sem permissão', () => {
    logar(['CIDADAO']);
    renderizar(<RotaProtegida perfis={['ADMIN']}><div>Conteúdo restrito</div></RotaProtegida>, { rota: '/x' });
    expect(screen.getByText('Acesso negado')).toBeInTheDocument();
  });

  it('libera perfil autorizado', () => {
    logar(['FISCAL'], 'FUNCIONARIO');
    renderizar(<RotaProtegida perfis={['FISCAL']}><div>Conteúdo restrito</div></RotaProtegida>, { rota: '/x' });
    expect(screen.getByText('Conteúdo restrito')).toBeInTheDocument();
  });
});

describe('menu administrativo por perfil', () => {
  const montar = () => render(
    <MemoryRouter initialEntries={['/admin']}><AuthProvider><ToastProvider><Routes><Route path="/admin" element={<AdminLayout />}><Route index element={<div>Início</div>} /></Route></Routes></ToastProvider></AuthProvider></MemoryRouter>,
  );
  it('operador de coleta não vê funcionários nem entregas', () => {
    logar(['OPERADOR_COLETA'], 'FUNCIONARIO');
    montar();
    expect(screen.getByRole('link', { name: 'Coleta seletiva' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Funcionários e permissões' })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Entregas e validações' })).not.toBeInTheDocument();
  });
  it('administrador vê todas as áreas', () => {
    logar(['ADMIN'], 'FUNCIONARIO');
    montar();
    ['Dashboard', 'Entregas e validações', 'Importação de planilhas', 'Funcionários e permissões', 'Auditoria e backup'].forEach((n) => expect(screen.getByRole('link', { name: n })).toBeInTheDocument());
  });
});

describe('CRUD administrativo', () => {
  const campos: CampoForm[] = [
    { nome: 'codigo', rotulo: 'Código', obrigatorio: true },
    { nome: 'raio', rotulo: 'Raio', tipo: 'numero' },
    { nome: 'materialIds', rotulo: 'Materiais', tipo: 'multi', opcoes: [{ valor: 1, rotulo: 'Papel' }] },
    { nome: 'ativo', rotulo: 'Ativo', tipo: 'check' },
  ];

  it('normaliza valores do formulário', () => {
    expect(normalizar(campos, { codigo: '', raio: '50', materialIds: ['1'], ativo: undefined })).toEqual({ codigo: null, raio: 50, materialIds: [1], ativo: false });
    expect(validarObrigatorios(campos, { codigo: '' }, false)).toEqual({ codigo: 'Campo obrigatório' });
  });

  it('lista, valida e cria registro', async () => {
    logar(['ADMIN'], 'FUNCIONARIO');
    const { chamadas } = mockFetch({
      'GET /api/admin/itens': { body: { conteudo: [{ id: 1, codigo: 'A1' }], pagina: 0, tamanho: 20, totalElementos: 1, totalPaginas: 1 } },
      'POST /api/admin/itens': { body: { id: 2, codigo: 'B2' } },
    });
    renderizar(<Crud<{ id: number; codigo: string }> titulo="Itens" endpoint="/api/admin/itens" colunas={[{ titulo: 'Código', valor: (x) => x.codigo }]} campos={campos} inicial={{ ativo: true }} paraForm={(x) => ({ ...x })} />);
    expect(await screen.findByText('A1')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Novo cadastro' }));
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(await screen.findByText('Campo obrigatório')).toBeInTheDocument();
    await userEvent.type(screen.getByLabelText('Código *'), 'B2');
    await userEvent.type(screen.getByLabelText('Raio'), '75');
    await userEvent.click(screen.getByLabelText('Papel'));
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    await waitFor(() => expect(chamadas.some((c) => c.metodo === 'POST')).toBe(true));
    expect(chamadas.find((c) => c.metodo === 'POST')!.corpo).toEqual({ codigo: 'B2', raio: 75, materialIds: [1], ativo: true });
  });
});
