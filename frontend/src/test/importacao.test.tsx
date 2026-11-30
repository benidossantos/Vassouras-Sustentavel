import { describe, expect, it } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import Importacao from '../paginas/admin/Importacao';
import { logar, mockFetch, renderizar } from './utilitarios';

const tpl = { tipo: 'BAIRROS', titulo: 'Bairros', descricao: 'Bairros do município.', chave: 'codigo_bairro', campos: [{ nome: 'codigo_bairro', descricao: 'Código', obrigatorio: true, exemplo: 'X' }, { nome: 'nome', descricao: 'Nome', obrigatorio: true, exemplo: 'Centro' }] };
const imp = (status: string, extra = {}) => ({ id: 9, lote: 'IMP-1', tipo: 'BAIRROS', nomeArquivo: 'b.csv', modo: 'UPSERT', status, totalLinhas: 4, inseridos: 2, atualizados: 0, ignorados: 0, rejeitados: 1, conflitos: 1, responsavel: 'Gestor', criadoEm: '2026-01-01T10:00:00Z', ...extra });

describe('importação de planilhas', () => {
  it('analisa, mostra pré-visualização com duplicidades e confirma', async () => {
    logar(['GESTOR_AMBIENTAL'], 'FUNCIONARIO');
    const { chamadas } = mockFetch({
      'GET /api/admin/importacoes/templates': { body: [tpl] },
      'GET /api/admin/importacoes': { body: { conteudo: [], pagina: 0, tamanho: 20, totalElementos: 0, totalPaginas: 0 } },
      'POST /api/admin/importacoes/analise': { body: { importacao: imp('ANALISADA'), colunasArquivo: ['codigo_bairro', 'nome'], mapeamento: { codigo_bairro: 'codigo_bairro', nome: 'nome' },
        itens: [{ id: 1, linha: 2, chaveNegocio: 'B1', dados: {}, acao: 'NOVO', erros: [] }, { id: 2, linha: 3, chaveNegocio: 'B2', dados: {}, acao: 'CONFLITO', erros: ['Identificador duplicado no arquivo (linhas 3, 4)'] }, { id: 3, linha: 5, chaveNegocio: 'B3', dados: {}, acao: 'INVALIDO', erros: ['zona: valor inválido'] }] } },
      'POST /api/admin/importacoes/9/confirmar': { body: imp('IMPORTADA', { mensagem: 'Importação concluída: 2 inseridos.' }) },
      'GET /api/admin/importacoes/9': { body: { importacao: imp('IMPORTADA', { mensagem: 'Importação concluída: 2 inseridos.' }), colunasArquivo: [], mapeamento: {}, itens: [] } },
    });
    renderizar(<Importacao />);
    await userEvent.selectOptions(await screen.findByLabelText('1. Tipo de planilha'), 'BAIRROS');
    expect(screen.getByRole('button', { name: 'Baixar template XLSX' })).toBeInTheDocument();
    const arquivo = new File(['codigo_bairro;nome\nB1;Centro'], 'b.csv', { type: 'text/csv' });
    await userEvent.upload(screen.getByLabelText('2. Arquivo (CSV ou XLSX)'), arquivo);
    await userEvent.click(screen.getByRole('button', { name: '3. Analisar arquivo' }));
    expect(await screen.findByText(/Identificador duplicado no arquivo/)).toBeInTheDocument();
    expect(screen.getByText('zona: valor inválido')).toBeInTheDocument();
    expect(screen.getByText('4. Mapeamento de colunas')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: '6. Confirmar importação' }));
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar' }));
    await waitFor(() => expect(chamadas.some((c) => c.url.pathname === '/api/admin/importacoes/9/confirmar')).toBe(true));
    expect(await screen.findByText('Relatório final')).toBeInTheDocument();
  });
});
