import { useState } from 'react';
import { api, baixar, obterBlobUrl } from '../../api/cliente';
import type { Bairro, Material, Pagina, PontoAdmin } from '../../api/tipos';
import { useApi } from '../../hooks/useApi';
import { useAuth } from '../../auth/AuthContext';
import { Confirmar, Modal, SeloDemo, Status, Carregando } from '../../componentes/Ui';
import { useToast } from '../../componentes/Toast';
import { MapaPontos } from '../../componentes/MapaPontos';
import { dataHora, rotulo } from '../../utilitarios/formato';
import { Crud, opcoesEnum, type CampoForm } from './Crud';

const CATEGORIAS = ['RECICLAVEL_SECO', 'ORGANICO', 'PERIGOSO', 'ELETRONICO', 'OLEO', 'VOLUMOSO', 'OUTRO'];

function useEdicaoAmbiental() {
  const { temPerfil } = useAuth();
  return temPerfil('ADMIN', 'GESTOR_AMBIENTAL');
}

export function Materiais() {
  const pode = useEdicaoAmbiental();
  const toast = useToast();
  const campos: CampoForm[] = [
    { nome: 'codigo', rotulo: 'Código', obrigatorio: true, ajuda: 'Identificador estável (letras, números, - ou _)' },
    { nome: 'nome', rotulo: 'Nome', obrigatorio: true },
    { nome: 'categoria', rotulo: 'Categoria', tipo: 'select', obrigatorio: true, opcoes: opcoesEnum(CATEGORIAS, rotulo) },
    { nome: 'unidadeMedida', rotulo: 'Unidade de medida', tipo: 'select', obrigatorio: true, opcoes: opcoesEnum(['KG', 'LITRO', 'UNIDADE'], rotulo) },
    { nome: 'descricao', rotulo: 'Descrição', tipo: 'textarea' },
    { nome: 'orientacoesDescarte', rotulo: 'Orientações de descarte', tipo: 'textarea' },
    { nome: 'palavrasChave', rotulo: 'Palavras-chave para busca', cheio: true, ajuda: 'Separadas por vírgula. Ex.: garrafa, pet, pote' },
    { nome: 'ativo', rotulo: 'Ativo', tipo: 'check' },
  ];
  return (
    <Crud<Material> titulo="Materiais" descricao="Materiais e resíduos atendidos. As regras de pontuação de cada material são configuradas em Pontos e recompensas."
      endpoint="/api/admin/materiais" colunas={[
        { titulo: 'Código', valor: (m) => m.codigo }, { titulo: 'Nome', valor: (m) => m.nome },
        { titulo: 'Categoria', valor: (m) => rotulo(m.categoria) }, { titulo: 'Unidade', valor: (m) => rotulo(m.unidadeMedida) },
        { titulo: 'Situação', valor: (m) => <Status valor={m.ativo ? 'ATIVO' : 'INATIVO'} /> },
      ]}
      campos={campos} podeEditar={pode} inicial={{ ativo: true, unidadeMedida: 'KG', categoria: 'RECICLAVEL_SECO' }}
      paraForm={(m) => ({ ...m })}
      acoes={(m, recarregar) => pode && (
        <button className="botao botao-secundario botao-pequeno" onClick={async () => {
          try { await api(`/api/admin/materiais/${m.id}/status`, { metodo: 'PATCH', params: { ativo: !m.ativo } }); toast(m.ativo ? 'Material desativado.' : 'Material ativado.'); recarregar(); } catch (e) { toast((e as Error).message, true); }
        }}>{m.ativo ? 'Desativar' : 'Ativar'}</button>
      )} />
  );
}

export function Bairros() {
  const pode = useEdicaoAmbiental();
  return (
    <Crud<Bairro> titulo="Bairros" descricao="Bairros e localidades. Use a importação de planilhas para carregar a lista oficial."
      endpoint="/api/admin/bairros" colunas={[
        { titulo: 'Código', valor: (b) => b.codigo }, { titulo: 'Nome', valor: (b) => b.nome }, { titulo: 'Região', valor: (b) => b.regiao ?? '—' },
        { titulo: 'Zona', valor: (b) => rotulo(b.zona) }, { titulo: 'Situação', valor: (b) => <Status valor={b.ativo ? 'ATIVO' : 'INATIVO'} /> },
      ]}
      campos={[
        { nome: 'codigo', rotulo: 'Código', obrigatorio: true }, { nome: 'nome', rotulo: 'Nome', obrigatorio: true },
        { nome: 'regiao', rotulo: 'Região/distrito' }, { nome: 'zona', rotulo: 'Zona', tipo: 'select', opcoes: opcoesEnum(['URBANA', 'RURAL'], rotulo) },
        { nome: 'latitude', rotulo: 'Latitude', tipo: 'numero', passo: 'any' }, { nome: 'longitude', rotulo: 'Longitude', tipo: 'numero', passo: 'any' },
        { nome: 'ativo', rotulo: 'Ativo', tipo: 'check' },
      ]}
      podeEditar={pode} inicial={{ ativo: true, zona: 'URBANA' }} paraForm={(b) => ({ ...b })} />
  );
}

export function Pontos() {
  const pode = useEdicaoAmbiental();
  const { temPerfil } = useAuth();
  const toast = useToast();
  const bairros = useApi<Pagina<Bairro>>('/api/admin/bairros', { tamanho: 200 });
  const materiais = useApi<Pagina<Material>>('/api/admin/materiais', { tamanho: 200, ativo: true });
  const [qr, setQr] = useState<{ ponto: PontoAdmin; url: string; conteudo: string } | null>(null);
  const [regenerar, setRegenerar] = useState<PontoAdmin | null>(null);
  const [detalhe, setDetalhe] = useState<PontoAdmin | null>(null);

  const abrirQr = async (p: PontoAdmin) => {
    try {
      const [url, c] = await Promise.all([obterBlobUrl(`/api/admin/pontos/${p.id}/qrcode?tamanho=600`), api<{ conteudo: string }>(`/api/admin/pontos/${p.id}/qrcode/conteudo`)]);
      setQr({ ponto: p, url, conteudo: c.conteudo });
    } catch (e) { toast((e as Error).message, true); }
  };

  const campos: CampoForm[] = [
    { nome: 'codigo', rotulo: 'Código (codigo_pev)', obrigatorio: true },
    { nome: 'nome', rotulo: 'Nome', obrigatorio: true },
    { nome: 'tipo', rotulo: 'Tipo', tipo: 'select', obrigatorio: true, opcoes: opcoesEnum(['PEV', 'ECOPONTO', 'COOPERATIVA', 'PARCEIRO', 'PREDIO_PUBLICO'], rotulo) },
    { nome: 'status', rotulo: 'Situação', tipo: 'select', obrigatorio: true, opcoes: opcoesEnum(['ATIVO', 'INATIVO', 'MANUTENCAO'], rotulo) },
    { nome: 'endereco', rotulo: 'Endereço', obrigatorio: true, cheio: true },
    { nome: 'bairroId', rotulo: 'Bairro', tipo: 'select', obrigatorio: true, opcoes: (bairros.dados?.conteudo ?? []).map((b) => ({ valor: b.id, rotulo: b.nome })) },
    { nome: 'horarioFuncionamento', rotulo: 'Horário de funcionamento' },
    { nome: 'latitude', rotulo: 'Latitude', tipo: 'numero', passo: 'any', obrigatorio: true },
    { nome: 'longitude', rotulo: 'Longitude', tipo: 'numero', passo: 'any', obrigatorio: true },
    { nome: 'raioMetros', rotulo: 'Raio de geolocalização (m)', tipo: 'numero', obrigatorio: true, ajuda: 'Distância máxima para registro da entrega (10 a 5000 m).' },
    { nome: 'modoValidacao', rotulo: 'Validação das entregas', tipo: 'select', obrigatorio: true, opcoes: opcoesEnum(['FUNCIONARIO', 'PESAGEM'], rotulo) },
    { nome: 'telefone', rotulo: 'Telefone' },
    { nome: 'responsavel', rotulo: 'Responsável' },
    { nome: 'descricao', rotulo: 'Descrição', tipo: 'textarea' },
    { nome: 'materialIds', rotulo: 'Materiais aceitos', tipo: 'multi', opcoes: (materiais.dados?.conteudo ?? []).map((m) => ({ valor: m.id, rotulo: m.nome })) },
    { nome: 'aceitaRegistro', rotulo: 'Aceita registro de entregas por QR Code', tipo: 'check', cheio: true },
  ];

  return (
    <>
      <Crud<PontoAdmin> titulo="Pontos de entrega" descricao="Cadastro de PEVs, ecopontos e parceiros, com materiais aceitos, raio de geolocalização e QR Code identificador."
        endpoint="/api/admin/pontos" campos={campos} podeEditar={pode}
        colunas={[
          { titulo: 'Código', valor: (p) => p.codigo },
          { titulo: 'Nome', valor: (p) => <>{p.nome} <SeloDemo mostrar={p.dadoDemonstracao} /></> },
          { titulo: 'Bairro', valor: (p) => p.bairro.nome },
          { titulo: 'Materiais', valor: (p) => p.materiais.map((m) => m.nome).join(', ') },
          { titulo: 'Validação', valor: (p) => rotulo(p.modoValidacao) },
          { titulo: 'Situação', valor: (p) => <Status valor={p.status} /> },
        ]}
        filtrosExtras={(params, set) => (
          <>
            <div className="campo"><label htmlFor="fp-b">Bairro</label><select id="fp-b" value={(params.bairroId as string) ?? ''} onChange={(e) => set({ bairroId: e.target.value })}><option value="">Todos</option>{(bairros.dados?.conteudo ?? []).map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}</select></div>
            <div className="campo"><label htmlFor="fp-s">Situação</label><select id="fp-s" value={(params.status as string) ?? ''} onChange={(e) => set({ status: e.target.value })}><option value="">Todas</option>{['ATIVO', 'INATIVO', 'MANUTENCAO'].map((s) => <option key={s} value={s}>{rotulo(s)}</option>)}</select></div>
          </>
        )}
        inicial={{ tipo: 'PEV', status: 'ATIVO', raioMetros: 100, modoValidacao: 'FUNCIONARIO', aceitaRegistro: true, materialIds: [], latitude: -22.4039, longitude: -43.6626 }}
        paraForm={(p) => ({ ...p, bairroId: p.bairro.id, materialIds: p.materiais.map((m) => m.id) })}
        acoes={(p) => (
          <>
            <button className="botao botao-secundario botao-pequeno" onClick={() => setDetalhe(p)}>Detalhes</button>
            {pode && <button className="botao botao-secundario botao-pequeno" onClick={() => abrirQr(p)}>QR Code</button>}
          </>
        )} />
      <Modal titulo={`QR Code — ${qr?.ponto.nome ?? ''}`} aberto={!!qr} aoFechar={() => { if (qr) URL.revokeObjectURL(qr.url); setQr(null); }}
        rodape={<>
          <button className="botao botao-perigo" onClick={() => qr && setRegenerar(qr.ponto)}>Gerar novo QR Code</button>
          <button className="botao botao-secundario" onClick={() => qr && baixar(`/api/admin/pontos/${qr.ponto.id}/qrcode`, { tamanho: 1200 }, `qrcode-${qr.ponto.codigo}.png`)}>Baixar PNG</button>
          <button className="botao" onClick={() => window.print()}>Imprimir</button>
        </>}>
        {qr && (
          <div className="centro">
            <img src={qr.url} alt={`QR Code do ponto ${qr.ponto.nome}`} style={{ width: 320, height: 320, margin: '0 auto' }} />
            <h3>{qr.ponto.nome}</h3>
            <p className="texto-suave">Leia com o celular para registrar sua entrega · Vassouras Sustentável</p>
            <p style={{ fontSize: '0.78rem', wordBreak: 'break-all' }} className="texto-suave">{qr.conteudo}</p>
            <div className="alerta alerta-info" style={{ textAlign: 'left' }}>O QR Code apenas identifica o ponto. As entregas continuam sujeitas a geolocalização, limites e validação.</div>
          </div>
        )}
      </Modal>
      <Confirmar aberto={!!regenerar} titulo="Gerar novo QR Code" perigo textoConfirmar="Gerar novo" aoCancelar={() => setRegenerar(null)}
        mensagem={<p>O QR Code atual de <strong>{regenerar?.nome}</strong> deixará de funcionar imediatamente. Será necessário imprimir e afixar o novo código. Continuar?</p>}
        aoConfirmar={async () => {
          if (!regenerar) return;
          try { await api(`/api/admin/pontos/${regenerar.id}/qrcode/regenerar`, { metodo: 'POST' }); toast('Novo QR Code gerado.'); const p = regenerar; setRegenerar(null); if (qr) URL.revokeObjectURL(qr.url); setQr(null); await abrirQr(p); } catch (e) { toast((e as Error).message, true); }
        }} />
      {detalhe && <DetalhePonto ponto={detalhe} aoFechar={() => setDetalhe(null)} verEntregas={temPerfil('ADMIN', 'GESTOR_AMBIENTAL', 'FISCAL')} verHistorico={pode} />}
    </>
  );
}

function DetalhePonto({ ponto, aoFechar, verEntregas, verHistorico }: { ponto: PontoAdmin; aoFechar: () => void; verEntregas: boolean; verHistorico: boolean }) {
  const entregas = useApi<Pagina<{ id: number; codigo: string; usuarioNome: string; status: string; criadoEm: string; pontosCreditados: number }>>(verEntregas ? `/api/admin/pontos/${ponto.id}/entregas` : null);
  const historico = useApi<Pagina<{ id: number; acao: string; usuarioEmail: string; detalhes: string; criadoEm: string }>>(verHistorico ? `/api/admin/pontos/${ponto.id}/historico` : null);
  return (
    <Modal titulo={ponto.nome} aberto aoFechar={aoFechar}>
      <dl className="detalhes-grade">
        <dt>Código</dt><dd>{ponto.codigo}</dd><dt>Endereço</dt><dd>{ponto.endereco} — {ponto.bairro.nome}</dd>
        <dt>Coordenadas</dt><dd>{ponto.latitude}, {ponto.longitude} (raio {ponto.raioMetros} m)</dd>
        <dt>Validação</dt><dd>{rotulo(ponto.modoValidacao)}</dd><dt>Atualizado</dt><dd>{dataHora(ponto.atualizadoEm)}</dd>
      </dl>
      <div style={{ margin: '14px 0' }}><MapaPontos pontos={[ponto]} pequeno mostrarLocalizacao={false} raio={ponto.raioMetros} /></div>
      {verEntregas && (<>
        <h3>Entregas recentes</h3>
        {entregas.carregando ? <Carregando /> : (entregas.dados?.conteudo ?? []).length === 0 ? <p className="texto-suave">Nenhuma entrega.</p> : (
          <div className="tabela-wrap"><table className="tabela"><thead><tr><th>Código</th><th>Cidadão</th><th>Data</th><th>Situação</th><th>Pontos</th></tr></thead>
            <tbody>{entregas.dados!.conteudo.map((e) => <tr key={e.id}><td>{e.codigo}</td><td>{e.usuarioNome}</td><td>{dataHora(e.criadoEm)}</td><td><Status valor={e.status} /></td><td>{e.pontosCreditados}</td></tr>)}</tbody></table></div>
        )}
      </>)}
      {verHistorico && (<>
        <h3 style={{ marginTop: 16 }}>Histórico de alterações</h3>
        {historico.carregando ? <Carregando /> : (historico.dados?.conteudo ?? []).length === 0 ? <p className="texto-suave">Sem registros.</p> : (
          <ul className="linha-tempo">{historico.dados!.conteudo.map((h) => <li key={h.id}><strong>{dataHora(h.criadoEm)}</strong> · {h.acao} · {h.usuarioEmail}<div className="texto-suave" style={{ fontSize: '0.82rem' }}>{h.detalhes}</div></li>)}</ul>
        )}
      </>)}
    </Modal>
  );
}
