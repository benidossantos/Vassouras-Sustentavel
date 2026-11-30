import { useState } from 'react';
import type { Bairro, Material, Pagina, PontoAdmin } from '../../api/tipos';
import { useApi } from '../../hooks/useApi';
import { Status } from '../../componentes/Ui';
import { DIAS_SEMANA, data, hora, numero, rotulo } from '../../utilitarios/formato';
import { Crud, opcoesEnum } from './Crud';

interface Rota { id: number; codigo: string; nome: string; descricao?: string; tipoColeta: string; ativo: boolean; bairros: Bairro[] }
interface Veiculo { id: number; codigo: string; placa: string; modelo?: string; tipo?: string; capacidadeKg?: number; ativo: boolean }
interface Equipe { id: number; codigo: string; nome: string; responsavel?: string; telefone?: string; quantidadeMembros?: number; ativo: boolean }
interface Programacao { id: number; codigo: string; rota: Rota; diaSemana: number; horaInicio?: string; horaFim?: string; equipe?: Equipe; veiculo?: Veiculo; status: string; observacao?: string; vigenciaInicio?: string; vigenciaFim?: string; materiais: { id: number; nome: string }[] }
interface Comunicado { id: number; titulo: string; mensagem: string; rotaId?: number; rota?: string; bairroId?: number; bairro?: string; dataInicio: string; dataFim?: string; ativo: boolean }
interface Registro { id: number; codigo: string; dataColeta: string; rota?: string; bairro?: string; ponto?: string; material: string; quantidade: number; unidade: string; tipoQuantidade: string; origem: string }

const ABAS = ['Rotas', 'Programações', 'Veículos', 'Equipes', 'Comunicados', 'Registros de coleta'];

export default function Coleta() {
  const [aba, setAba] = useState(ABAS[0]);
  const bairros = useApi<Pagina<Bairro>>('/api/admin/bairros', { tamanho: 200 });
  const materiais = useApi<Pagina<Material>>('/api/admin/materiais', { tamanho: 200 });
  const rotas = useApi<Rota[]>('/api/admin/coleta/rotas');
  const veiculos = useApi<Veiculo[]>('/api/admin/coleta/veiculos');
  const equipes = useApi<Equipe[]>('/api/admin/coleta/equipes');
  const pontos = useApi<Pagina<PontoAdmin>>('/api/admin/pontos', { tamanho: 200 });
  const opBairros = (bairros.dados?.conteudo ?? []).map((b) => ({ valor: b.id, rotulo: b.nome }));
  const opMateriais = (materiais.dados?.conteudo ?? []).map((m) => ({ valor: m.id, rotulo: m.nome }));
  const opRotas = (rotas.dados ?? []).map((r) => ({ valor: r.id, rotulo: r.nome }));
  const recarregarAux = () => { void rotas.recarregar(); void veiculos.recarregar(); void equipes.recarregar(); };

  return (
    <>
      <div className="abas" role="tablist">{ABAS.map((a) => <button key={a} role="tab" aria-selected={aba === a} className={aba === a ? 'ativo' : ''} onClick={() => { setAba(a); recarregarAux(); }}>{a}</button>)}</div>
      {aba === 'Rotas' && (
        <Crud<Rota> titulo="Rotas" endpoint="/api/admin/coleta/rotas" filtroTexto={false}
          colunas={[{ titulo: 'Código', valor: (r) => r.codigo }, { titulo: 'Nome', valor: (r) => r.nome }, { titulo: 'Tipo', valor: (r) => rotulo(r.tipoColeta) },
            { titulo: 'Bairros', valor: (r) => r.bairros.map((b) => b.nome).join(', ') }, { titulo: 'Situação', valor: (r) => <Status valor={r.ativo ? 'ATIVO' : 'INATIVO'} /> }]}
          campos={[{ nome: 'codigo', rotulo: 'Código', obrigatorio: true }, { nome: 'nome', rotulo: 'Nome', obrigatorio: true },
            { nome: 'tipoColeta', rotulo: 'Tipo de coleta', tipo: 'select', obrigatorio: true, opcoes: opcoesEnum(['SELETIVA', 'ORGANICA', 'ESPECIAL', 'VOLUMOSOS'], rotulo) },
            { nome: 'ativo', rotulo: 'Ativa', tipo: 'check' }, { nome: 'descricao', rotulo: 'Descrição', tipo: 'textarea' },
            { nome: 'bairroIds', rotulo: 'Bairros atendidos', tipo: 'multi', opcoes: opBairros }]}
          inicial={{ tipoColeta: 'SELETIVA', ativo: true, bairroIds: [] }} paraForm={(r) => ({ ...r, bairroIds: r.bairros.map((b) => b.id) })} />
      )}
      {aba === 'Programações' && (
        <Crud<Programacao> titulo="Programações de coleta" descricao="Dias e horários exibidos ao cidadão na consulta pública." endpoint="/api/admin/coleta/programacoes" filtroTexto={false}
          colunas={[{ titulo: 'Código', valor: (p) => p.codigo }, { titulo: 'Rota', valor: (p) => p.rota.nome }, { titulo: 'Dia', valor: (p) => DIAS_SEMANA[p.diaSemana] },
            { titulo: 'Horário', valor: (p) => p.horaInicio ? `${hora(p.horaInicio)}–${hora(p.horaFim)}` : '—' }, { titulo: 'Materiais', valor: (p) => p.materiais.map((m) => m.nome).join(', ') },
            { titulo: 'Equipe / veículo', valor: (p) => [p.equipe?.nome, p.veiculo?.placa].filter(Boolean).join(' / ') || '—' }, { titulo: 'Situação', valor: (p) => <Status valor={p.status} /> }]}
          campos={[{ nome: 'codigo', rotulo: 'Código', obrigatorio: true }, { nome: 'rotaId', rotulo: 'Rota', tipo: 'select', obrigatorio: true, opcoes: opRotas },
            { nome: 'diaSemana', rotulo: 'Dia da semana', tipo: 'select', obrigatorio: true, opcoes: [1, 2, 3, 4, 5, 6, 7].map((d) => ({ valor: d, rotulo: DIAS_SEMANA[d] })) },
            { nome: 'status', rotulo: 'Situação', tipo: 'select', obrigatorio: true, opcoes: opcoesEnum(['ATIVA', 'SUSPENSA', 'ALTERADA', 'ENCERRADA'], rotulo) },
            { nome: 'horaInicio', rotulo: 'Hora de início', tipo: 'hora' }, { nome: 'horaFim', rotulo: 'Hora de término', tipo: 'hora' },
            { nome: 'equipeId', rotulo: 'Equipe', tipo: 'select', opcoes: (equipes.dados ?? []).map((e) => ({ valor: e.id, rotulo: e.nome })) },
            { nome: 'veiculoId', rotulo: 'Veículo', tipo: 'select', opcoes: (veiculos.dados ?? []).map((v) => ({ valor: v.id, rotulo: `${v.placa} ${v.modelo ?? ''}` })) },
            { nome: 'vigenciaInicio', rotulo: 'Vigência - início', tipo: 'data' }, { nome: 'vigenciaFim', rotulo: 'Vigência - fim', tipo: 'data' },
            { nome: 'observacao', rotulo: 'Observação ao cidadão', cheio: true }, { nome: 'materialIds', rotulo: 'Materiais recolhidos', tipo: 'multi', opcoes: opMateriais }]}
          inicial={{ status: 'ATIVA', diaSemana: 1, materialIds: [] }}
          paraForm={(p) => ({ ...p, rotaId: p.rota.id, equipeId: p.equipe?.id, veiculoId: p.veiculo?.id, horaInicio: hora(p.horaInicio), horaFim: hora(p.horaFim), materialIds: p.materiais.map((m) => m.id) })}
          transformar={(v) => ({ ...v, diaSemana: Number(v.diaSemana) })} />
      )}
      {aba === 'Veículos' && (
        <Crud<Veiculo> titulo="Veículos" endpoint="/api/admin/coleta/veiculos" filtroTexto={false}
          colunas={[{ titulo: 'Código', valor: (v) => v.codigo }, { titulo: 'Placa', valor: (v) => v.placa }, { titulo: 'Modelo', valor: (v) => v.modelo ?? '—' },
            { titulo: 'Capacidade', valor: (v) => v.capacidadeKg ? `${numero(v.capacidadeKg)} kg` : '—' }, { titulo: 'Situação', valor: (v) => <Status valor={v.ativo ? 'ATIVO' : 'INATIVO'} /> }]}
          campos={[{ nome: 'codigo', rotulo: 'Código', obrigatorio: true }, { nome: 'placa', rotulo: 'Placa', obrigatorio: true }, { nome: 'modelo', rotulo: 'Modelo' },
            { nome: 'tipo', rotulo: 'Tipo' }, { nome: 'capacidadeKg', rotulo: 'Capacidade (kg)', tipo: 'numero' }, { nome: 'ativo', rotulo: 'Ativo', tipo: 'check' }]}
          inicial={{ ativo: true }} paraForm={(v) => ({ ...v })} />
      )}
      {aba === 'Equipes' && (
        <Crud<Equipe> titulo="Equipes" endpoint="/api/admin/coleta/equipes" filtroTexto={false}
          colunas={[{ titulo: 'Código', valor: (e) => e.codigo }, { titulo: 'Nome', valor: (e) => e.nome }, { titulo: 'Responsável', valor: (e) => e.responsavel ?? '—' },
            { titulo: 'Membros', valor: (e) => e.quantidadeMembros ?? '—' }, { titulo: 'Situação', valor: (e) => <Status valor={e.ativo ? 'ATIVO' : 'INATIVO'} /> }]}
          campos={[{ nome: 'codigo', rotulo: 'Código', obrigatorio: true }, { nome: 'nome', rotulo: 'Nome', obrigatorio: true }, { nome: 'responsavel', rotulo: 'Responsável' },
            { nome: 'telefone', rotulo: 'Telefone' }, { nome: 'quantidadeMembros', rotulo: 'Quantidade de membros', tipo: 'numero' }, { nome: 'ativo', rotulo: 'Ativa', tipo: 'check' }]}
          inicial={{ ativo: true }} paraForm={(e) => ({ ...e })} />
      )}
      {aba === 'Comunicados' && (
        <Crud<Comunicado> titulo="Comunicados e alterações" descricao="Avisos exibidos na página pública da coleta seletiva durante o período informado." endpoint="/api/admin/coleta/comunicados" filtroTexto={false}
          colunas={[{ titulo: 'Título', valor: (c) => c.titulo }, { titulo: 'Rota / bairro', valor: (c) => [c.rota, c.bairro].filter(Boolean).join(' / ') || 'Geral' },
            { titulo: 'Período', valor: (c) => `${data(c.dataInicio)} – ${c.dataFim ? data(c.dataFim) : 'indeterminado'}` }, { titulo: 'Situação', valor: (c) => <Status valor={c.ativo ? 'ATIVO' : 'INATIVO'} /> }]}
          campos={[{ nome: 'titulo', rotulo: 'Título', obrigatorio: true, cheio: true }, { nome: 'mensagem', rotulo: 'Mensagem', tipo: 'textarea', obrigatorio: true },
            { nome: 'rotaId', rotulo: 'Rota afetada', tipo: 'select', opcoes: opRotas }, { nome: 'bairroId', rotulo: 'Bairro afetado', tipo: 'select', opcoes: opBairros },
            { nome: 'dataInicio', rotulo: 'Início', tipo: 'data', obrigatorio: true }, { nome: 'dataFim', rotulo: 'Fim', tipo: 'data' }, { nome: 'ativo', rotulo: 'Ativo', tipo: 'check' }]}
          inicial={{ ativo: true, dataInicio: new Date().toISOString().slice(0, 10) }} paraForm={(c) => ({ ...c })} />
      )}
      {aba === 'Registros de coleta' && (
        <Crud<Registro> titulo="Registros de coleta e pesagem" descricao="Quantidades coletadas por rota/bairro/ponto. Registros históricos podem ser importados por planilha."
          endpoint="/api/admin/coleta/registros" filtroTexto={false} rotuloNovo="Novo registro" podeEditar={false} podeCriar
          colunas={[{ titulo: 'Data', valor: (r) => data(r.dataColeta) }, { titulo: 'Rota', valor: (r) => r.rota ?? '—' }, { titulo: 'Bairro', valor: (r) => r.bairro ?? '—' },
            { titulo: 'Ponto', valor: (r) => r.ponto ?? '—' }, { titulo: 'Material', valor: (r) => r.material }, { titulo: 'Quantidade', valor: (r) => `${numero(r.quantidade, 3)} ${rotulo(r.unidade)}` },
            { titulo: 'Tipo', valor: (r) => rotulo(r.tipoQuantidade) }, { titulo: 'Origem', valor: (r) => r.origem }]}
          campos={[{ nome: 'dataColeta', rotulo: 'Data', tipo: 'data', obrigatorio: true }, { nome: 'materialId', rotulo: 'Material', tipo: 'select', obrigatorio: true, opcoes: opMateriais },
            { nome: 'quantidade', rotulo: 'Quantidade', tipo: 'numero', passo: 'any', obrigatorio: true },
            { nome: 'tipoQuantidade', rotulo: 'Natureza da quantidade', tipo: 'select', obrigatorio: true, opcoes: [{ valor: 'PESADA', rotulo: 'Pesada (balança)' }, { valor: 'VALIDADA', rotulo: 'Validada' }, { valor: 'DECLARADA', rotulo: 'Declarada / estimada' }] },
            { nome: 'rotaId', rotulo: 'Rota', tipo: 'select', opcoes: opRotas }, { nome: 'bairroId', rotulo: 'Bairro', tipo: 'select', opcoes: opBairros },
            { nome: 'pontoId', rotulo: 'Ponto de entrega', tipo: 'select', opcoes: (pontos.dados?.conteudo ?? []).map((p) => ({ valor: p.id, rotulo: p.nome })) },
            { nome: 'observacao', rotulo: 'Observação', cheio: true }]}
          inicial={{ tipoQuantidade: 'PESADA', dataColeta: new Date().toISOString().slice(0, 10) }} paraForm={(r) => ({ ...r })} />
      )}
    </>
  );
}
