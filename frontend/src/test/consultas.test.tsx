import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { mockFetch, renderizar } from './utilitarios';

vi.mock('../componentes/MapaPontos', () => ({ MapaPontos: ({ pontos }: { pontos: unknown[] }) => <div data-testid="mapa">{pontos.length} pontos no mapa</div> }));

const { default: OndeDescartar } = await import('../paginas/publico/OndeDescartar');
const { default: ColetaSeletiva } = await import('../paginas/publico/ColetaSeletiva');

const ponto = { id: 7, codigo: 'P7', nome: 'Ecoponto Centro', tipo: 'ECOPONTO', endereco: 'Praça', bairro: { id: 1, nome: 'Centro' }, latitude: -22.4, longitude: -43.6, status: 'ATIVO', aceitaRegistro: true, dadoDemonstracao: true, materiais: [{ id: 6, nome: 'Pilhas e baterias' }] };

describe('Onde descartar?', () => {
  it('busca material e lista somente pontos que o aceitam', async () => {
    const { chamadas } = mockFetch({
      'GET /api/publico/bairros': { body: [] },
      'GET /api/publico/onde-descartar': { body: { materiais: [{ id: 6, codigo: 'PILHAS', nome: 'Pilhas e baterias', categoria: 'PERIGOSO', orientacoesDescarte: 'Não descarte no lixo comum.', unidadeMedida: 'UNIDADE', ativo: true }], pontos: [ponto] } },
    });
    renderizar(<OndeDescartar />, { rota: '/onde-descartar?termo=pilha' });
    expect(await screen.findByRole('heading', { name: 'Pilhas e baterias' })).toBeInTheDocument();
    expect(screen.getByText('Não descarte no lixo comum.')).toBeInTheDocument();
    expect(screen.getByText('Ecoponto Centro')).toBeInTheDocument();
    expect(screen.getByTestId('mapa')).toHaveTextContent('1 pontos');
    expect(chamadas.find((c) => c.url.pathname === '/api/publico/onde-descartar')?.url.searchParams.get('termo')).toBe('pilha');
  });

  it('informa quando nenhum material é encontrado', async () => {
    mockFetch({ 'GET /api/publico/bairros': { body: [] }, 'GET /api/publico/onde-descartar': { body: { materiais: [], pontos: [] } } });
    renderizar(<OndeDescartar />, { rota: '/onde-descartar?termo=xyz' });
    expect(await screen.findByText(/Nenhum material encontrado/)).toBeInTheDocument();
  });

  it('nova busca atualiza a consulta', async () => {
    const { chamadas } = mockFetch({ 'GET /api/publico/bairros': { body: [] }, 'GET /api/publico/onde-descartar': { body: { materiais: [], pontos: [] } } });
    renderizar(<OndeDescartar />, { rota: '/onde-descartar' });
    await userEvent.type(screen.getByLabelText('Material'), 'óleo');
    await userEvent.click(screen.getByRole('button', { name: 'Buscar' }));
    await screen.findAllByText(/Nenhum material/);
    expect(chamadas.some((c) => c.url.searchParams.get('termo') === 'óleo')).toBe(true);
  });
});

describe('Coleta seletiva', () => {
  it('agrupa a programação por dia e mostra comunicados', async () => {
    mockFetch({
      'GET /api/publico/bairros': { body: [] },
      'GET /api/publico/coleta/comunicados': { body: [{ id: 1, titulo: 'Coleta remarcada', mensagem: 'Feriado municipal', dataInicio: '2026-01-01', ativo: true }] },
      'GET /api/publico/coleta/programacao': { body: [{ id: 1, rota: 'Rota Centro', tipoColeta: 'SELETIVA', diaSemana: 1, horaInicio: '08:00:00', horaFim: '12:00:00', status: 'ATIVA', bairros: [{ id: 1, nome: 'Centro' }], materiais: [{ id: 1, nome: 'Papel' }] }] },
    });
    renderizar(<ColetaSeletiva />);
    expect(await screen.findByText('Segunda-feira')).toBeInTheDocument();
    expect(screen.getByText(/08:00 às 12:00/)).toBeInTheDocument();
    expect(screen.getByText('Coleta remarcada')).toBeInTheDocument();
  });
});
