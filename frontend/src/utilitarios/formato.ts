export const DIAS_SEMANA = ['', 'Segunda-feira', 'Terça-feira', 'Quarta-feira', 'Quinta-feira', 'Sexta-feira', 'Sábado', 'Domingo'];

export const ROTULOS: Record<string, string> = {
  RECICLAVEL_SECO: 'Reciclável seco',
  ORGANICO: 'Orgânico',
  PERIGOSO: 'Resíduo perigoso',
  ELETRONICO: 'Eletroeletrônico',
  OLEO: 'Óleo',
  VOLUMOSO: 'Volumoso',
  OUTRO: 'Outro',
  KG: 'kg',
  LITRO: 'litro(s)',
  UNIDADE: 'unidade(s)',
  PEV: 'PEV',
  ECOPONTO: 'Ecoponto',
  COOPERATIVA: 'Cooperativa',
  PARCEIRO: 'Parceiro',
  PREDIO_PUBLICO: 'Prédio público',
  ATIVO: 'Ativo',
  INATIVO: 'Inativo',
  MANUTENCAO: 'Em manutenção',
  PENDENTE: 'Aguardando validação',
  EM_REVISAO: 'Em revisão',
  APROVADA: 'Aprovada',
  RECUSADA: 'Recusada',
  ESTORNADA: 'Estornada',
  CREDITO: 'Crédito',
  DEBITO: 'Débito',
  ESTORNO: 'Estorno',
  EXPIRACAO: 'Expiração',
  SOLICITADO: 'Solicitado',
  APROVADO: 'Aprovado',
  ENTREGUE: 'Entregue',
  CANCELADO: 'Cancelado',
  ABERTA: 'Aberta',
  EM_ANALISE: 'Em análise',
  EM_ANDAMENTO: 'Em andamento',
  RESOLVIDA: 'Resolvida',
  INDEFERIDA: 'Indeferida',
  CANCELADA: 'Cancelada',
  DESCARTE_IRREGULAR: 'Descarte irregular',
  PROBLEMA_PONTO: 'Problema em ponto de coleta',
  SOLICITAR_RECOLHIMENTO: 'Solicitar recolhimento',
  SUGERIR_PONTO: 'Sugerir novo ponto',
  SUGESTAO: 'Sugestão',
  SELO: 'Selo',
  CERTIFICADO: 'Certificado',
  BRINDE: 'Brinde',
  DESCONTO_PARCEIRO: 'Desconto em parceiro',
  BENEFICIO_MUNICIPAL: 'Benefício municipal',
  SELETIVA: 'Coleta seletiva',
  ESPECIAL: 'Coleta especial',
  VOLUMOSOS: 'Volumosos',
  ATIVA: 'Ativa',
  SUSPENSA: 'Suspensa',
  ALTERADA: 'Alterada',
  ENCERRADA: 'Encerrada',
  ENTREGA_MATERIAL: 'Entrega de material',
  CAMPANHA: 'Campanha',
  OUTRA: 'Outra atividade',
  ENTREGA: 'Entrega',
  RESGATE: 'Resgate',
  ATIVIDADE: 'Atividade',
  AJUSTE: 'Ajuste',
  FUNCIONARIO: 'Validação por funcionário',
  PESAGEM: 'Pesagem obrigatória',
  RASCUNHO: 'Rascunho',
  PUBLICADA: 'Publicada',
  ARQUIVADA: 'Arquivada',
  NOTICIA: 'Notícia',
  EDUCACAO: 'Educação ambiental',
  INICIATIVA: 'Iniciativa',
  COMUNICADO: 'Comunicado',
  INSCRITO: 'Inscrito',
  CONFIRMADO: 'Confirmado',
  BAIXA: 'Baixa',
  NORMAL: 'Normal',
  ALTA: 'Alta',
  URGENTE: 'Urgente',
  URBANA: 'Urbana',
  RURAL: 'Rural',
  ADMIN: 'Administrador geral',
  GESTOR_AMBIENTAL: 'Gestor ambiental',
  OPERADOR_COLETA: 'Operador de coleta',
  FISCAL: 'Fiscal / validador',
  GESTOR_CAMPANHAS: 'Gestor de campanhas',
  CIDADAO: 'Cidadão',
  BLOQUEADO: 'Bloqueado',
  NOVO: 'Novo',
  ATUALIZAR: 'Atualizar',
  IGNORAR: 'Ignorar',
  INVALIDO: 'Inválido',
  CONFLITO: 'Conflito (revisão)',
  ANALISADA: 'Analisada',
  IMPORTADA: 'Importada',
  FALHOU: 'Falhou',
  UPSERT: 'Inserir e atualizar',
  SOMENTE_NOVOS: 'Somente novos',
};

export const rotulo = (v?: string | null) => (v ? ROTULOS[v] ?? v : '—');

export function data(v?: string | null) {
  if (!v) return '—';
  const d = v.length === 10 ? new Date(`${v}T12:00:00`) : new Date(v);
  return d.toLocaleDateString('pt-BR');
}

export function dataHora(v?: string | null) {
  if (!v) return '—';
  return new Date(v).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' });
}

export const numero = (v?: number | null, casas = 0) =>
  v === undefined || v === null ? '—' : Number(v).toLocaleString('pt-BR', { maximumFractionDigits: casas, minimumFractionDigits: 0 });

export const hora = (v?: string | null) => (v ? v.substring(0, 5) : '');

export function mascararCpf(v: string) {
  const d = v.replace(/\D/g, '').slice(0, 11);
  return d.replace(/(\d{3})(\d)/, '$1.$2').replace(/(\d{3})(\d)/, '$1.$2').replace(/(\d{3})(\d{1,2})$/, '$1-$2');
}

export function mascararTelefone(v: string) {
  const d = v.replace(/\D/g, '').slice(0, 11);
  if (d.length <= 10) return d.replace(/(\d{2})(\d)/, '($1) $2').replace(/(\d{4})(\d)/, '$1-$2');
  return d.replace(/(\d{2})(\d)/, '($1) $2').replace(/(\d{5})(\d)/, '$1-$2');
}

/** Validação de CPF (dígitos verificadores) - espelha a validação do backend. */
export function cpfValido(cpf: string) {
  const n = cpf.replace(/\D/g, '');
  if (n.length !== 11 || /^(\d)\1{10}$/.test(n)) return false;
  const dig = (len: number) => {
    let s = 0;
    for (let i = 0; i < len; i++) s += Number(n[i]) * (len + 1 - i);
    const r = (s * 10) % 11;
    return r === 10 ? 0 : r;
  };
  return dig(9) === Number(n[9]) && dig(10) === Number(n[10]);
}

export function senhaForte(s: string) {
  return s.length >= 8 && s.length <= 72 && /[A-Za-z]/.test(s) && /\d/.test(s);
}

export const emailValido = (e: string) => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(e);

/** Distância em metros (Haversine) - usada apenas como orientação; a validação oficial ocorre no backend. */
export function distanciaMetros(lat1: number, lon1: number, lat2: number, lon2: number) {
  const R = 6371000;
  const rad = (x: number) => (x * Math.PI) / 180;
  const dLat = rad(lat2 - lat1);
  const dLon = rad(lon2 - lon1);
  const a = Math.sin(dLat / 2) ** 2 + Math.cos(rad(lat1)) * Math.cos(rad(lat2)) * Math.sin(dLon / 2) ** 2;
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

export function novaChave() {
  if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) return crypto.randomUUID();
  return `k-${Date.now()}-${Math.random().toString(36).slice(2, 12)}`;
}
