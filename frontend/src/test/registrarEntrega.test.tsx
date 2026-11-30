import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { logar, mockFetch, renderizar } from './utilitarios';

// O leitor real usa a câmera; no teste simulamos a leitura de um QR Code.
let conteudoLido = 'http://localhost:5173/registrar-entrega?pev=TOKENVALIDOABCDEFGHIJ';
vi.mock('../componentes/LeitorQr', () => ({
  LeitorQr: ({ aoLer }: { aoLer: (t: string) => void }) => <button onClick={() => aoLer(conteudoLido)}>Simular leitura</button>,
}));
const { default: RegistrarEntrega } = await import('../paginas/cidadao/RegistrarEntrega');

const ponto = { id: 1, codigo: 'P1', nome: 'PEV Praça', tipo: 'PEV', endereco: 'Praça', bairro: { id: 1, nome: 'Centro' }, latitude: -22.4036, longitude: -43.6627, status: 'ATIVO', aceitaRegistro: true, dadoDemonstracao: false,
  materiais: [{ id: 10, nome: 'Papel e papelão', unidadeMedida: 'KG', categoria: 'RECICLAVEL_SECO', codigo: 'PAPEL' }, { id: 11, nome: 'Vidro', unidadeMedida: 'KG', categoria: 'RECICLAVEL_SECO', codigo: 'VIDRO' }] };

function mockGeo(ok = true) {
  Object.defineProperty(navigator, 'geolocation', {
    configurable: true,
    value: {
      getCurrentPosition: (sucesso: PositionCallback, erro: PositionErrorCallback) => ok
        ? sucesso({ coords: { latitude: -22.4037, longitude: -43.6627, accuracy: 9 } } as GeolocationPosition)
        : erro({ code: 1, PERMISSION_DENIED: 1 } as GeolocationPositionError),
    },
  });
}

describe('registro de entrega por QR Code', () => {
  beforeEach(() => {
    logar(['CIDADAO']);
    conteudoLido = 'http://localhost:5173/registrar-entrega?pev=TOKENVALIDOABCDEFGHIJ';
  });

  it('fluxo completo: ler QR, localizar, selecionar material e enviar', async () => {
    mockGeo();
    const { chamadas } = mockFetch({
      'GET /api/publico/pontos/qr': { body: ponto },
      'POST /api/me/entregas': { status: 201, body: { id: 5, codigo: 'ENT-1', status: 'PENDENTE', pontosCreditados: 0, itens: [] } },
    });
    renderizar(<RegistrarEntrega />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir câmera' }));
    await userEvent.click(screen.getByRole('button', { name: 'Simular leitura' }));
    expect(await screen.findByText('PEV Praça')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: /Autorizar e obter localização/ }));
    expect(await screen.findByText(/Quais materiais/)).toBeInTheDocument();
    // somente os materiais aceitos pelo ponto são exibidos
    expect(screen.getByLabelText('Papel e papelão')).toBeInTheDocument();
    await userEvent.click(screen.getByLabelText('Papel e papelão'));
    const qtd = screen.getByLabelText('Quantidade de Papel e papelão');
    await userEvent.clear(qtd);
    await userEvent.type(qtd, '3,5');
    await userEvent.click(screen.getByRole('button', { name: 'Registrar entrega' }));
    expect(await screen.findByText('Entrega registrada!')).toBeInTheDocument();
    expect(screen.getByText(/Os pontos serão creditados somente após a validação da Prefeitura/)).toBeInTheDocument();
    const envio = chamadas.find((c) => c.metodo === 'POST')!.corpo as Record<string, unknown>;
    expect(envio).toMatchObject({ qrCode: conteudoLido, latitude: -22.4037, longitude: -43.6627, precisaoMetros: 9, itens: [{ materialId: 10, quantidade: 3.5 }] });
    expect(String(envio.chaveIdempotencia).length).toBeGreaterThanOrEqual(8);
  });

  it('QR Code inválido exibe a mensagem do servidor', async () => {
    conteudoLido = 'https://site-qualquer.com';
    mockFetch({ 'GET /api/publico/pontos/qr': { status: 422, body: { codigo: 'QR_INVALIDO', mensagem: 'QR Code inválido: este código não pertence a um ponto de entrega da plataforma.' } } });
    renderizar(<RegistrarEntrega />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir câmera' }));
    await userEvent.click(screen.getByRole('button', { name: 'Simular leitura' }));
    expect(await screen.findByText(/não pertence a um ponto/)).toBeInTheDocument();
  });

  it('exige autorização de localização', async () => {
    mockGeo(false);
    mockFetch({ 'GET /api/publico/pontos/qr': { body: ponto } });
    renderizar(<RegistrarEntrega />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir câmera' }));
    await userEvent.click(screen.getByRole('button', { name: 'Simular leitura' }));
    await userEvent.click(await screen.findByRole('button', { name: /Autorizar e obter localização/ }));
    expect(await screen.findByText(/precisa autorizar a localização/)).toBeInTheDocument();
  });

  it('erro antifraude do servidor (fora do raio) é exibido', async () => {
    mockGeo();
    mockFetch({ 'GET /api/publico/pontos/qr': { body: ponto }, 'POST /api/me/entregas': { status: 422, body: { codigo: 'FORA_DO_RAIO', mensagem: 'Você está a 500 m do ponto.' } } });
    renderizar(<RegistrarEntrega />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir câmera' }));
    await userEvent.click(screen.getByRole('button', { name: 'Simular leitura' }));
    await userEvent.click(await screen.findByRole('button', { name: /Autorizar e obter localização/ }));
    await userEvent.click(await screen.findByLabelText('Vidro'));
    await userEvent.click(screen.getByRole('button', { name: 'Registrar entrega' }));
    expect(await screen.findByText('Você está a 500 m do ponto.')).toBeInTheDocument();
  });
});
