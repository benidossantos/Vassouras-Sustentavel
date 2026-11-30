export interface Pagina<T> {
  conteudo: T[];
  pagina: number;
  tamanho: number;
  totalElementos: number;
  totalPaginas: number;
}

export interface Bairro {
  id: number;
  codigo: string;
  nome: string;
  regiao?: string;
  zona: string;
  latitude?: number;
  longitude?: number;
  ativo: boolean;
}

export interface Material {
  id: number;
  codigo: string;
  nome: string;
  categoria: string;
  descricao?: string;
  orientacoesDescarte?: string;
  unidadeMedida: string;
  palavrasChave?: string;
  ativo: boolean;
}

export interface MaterialResumo {
  id: number;
  codigo: string;
  nome: string;
  categoria: string;
  unidadeMedida: string;
}

export interface PontoPublico {
  id: number;
  codigo: string;
  nome: string;
  tipo: string;
  descricao?: string;
  endereco: string;
  bairro: Bairro;
  latitude: number;
  longitude: number;
  horarioFuncionamento?: string;
  telefone?: string;
  status: string;
  aceitaRegistro: boolean;
  dadoDemonstracao: boolean;
  materiais: MaterialResumo[];
}

export interface PontoAdmin extends PontoPublico {
  raioMetros: number;
  responsavel?: string;
  modoValidacao: string;
  criadoEm: string;
  atualizadoEm: string;
}

export interface ProgramacaoPublica {
  id: number;
  rota: string;
  tipoColeta: string;
  diaSemana: number;
  horaInicio?: string;
  horaFim?: string;
  status: string;
  observacao?: string;
  bairros: Bairro[];
  materiais: MaterialResumo[];
}

export interface Comunicado {
  id: number;
  titulo: string;
  mensagem: string;
  rotaId?: number;
  rota?: string;
  bairroId?: number;
  bairro?: string;
  dataInicio: string;
  dataFim?: string;
  ativo: boolean;
}

export interface Noticia {
  id: number;
  titulo: string;
  slug: string;
  resumo?: string;
  conteudo: string;
  imagemUrl?: string;
  categoria: string;
  destaqueHome: boolean;
  status: string;
  publicadoEm?: string;
  dadoDemonstracao: boolean;
}

export interface Campanha {
  id: number;
  titulo: string;
  slug: string;
  resumo?: string;
  descricao?: string;
  imagemUrl?: string;
  dataInicio: string;
  dataFim: string;
  pontosParticipacao: number;
  vagas?: number;
  inscritos: number;
  destaqueHome: boolean;
  status: string;
  vigente: boolean;
  dadoDemonstracao: boolean;
}

export interface Recompensa {
  id: number;
  nome: string;
  descricao?: string;
  tipo: string;
  custoPontos: number;
  estoque?: number;
  limitePorUsuario?: number;
  parceiro?: { id: number; nome: string };
  imagemUrl?: string;
  requerRegulamentacao: boolean;
  regulamentacaoRef?: string;
  ativa: boolean;
  disponivel: boolean;
  dadoDemonstracao: boolean;
}

export interface Regra {
  id: number;
  codigo: string;
  nome: string;
  tipoAtividade: string;
  materialId?: number;
  material?: string;
  pontosPorUnidade: number;
  unidade?: string;
  limitePontosPeriodo?: number;
  periodoLimiteDias?: number;
  validadeDias?: number;
  vigenciaInicio?: string;
  vigenciaFim?: string;
  ativa: boolean;
}

export interface ItemEntrega {
  id: number;
  materialId: number;
  material: string;
  unidade: string;
  quantidadeDeclarada: number;
  quantidadeValidada?: number;
  pontos: number;
}

export interface Entrega {
  id: number;
  codigo: string;
  pontoId: number;
  ponto: string;
  status: string;
  pontosCreditados: number;
  distanciaMetros?: number;
  criadoEm: string;
  justificativa?: string;
  itens: ItemEntrega[];
}

export interface Movimentacao {
  id: number;
  tipo: string;
  pontos: number;
  origemTipo: string;
  origemId?: number;
  material?: string;
  descricao: string;
  referenciaId?: number;
  expiraEm?: string;
  criadoEm: string;
}

export interface Resgate {
  id: number;
  codigo: string;
  usuarioId: number;
  usuarioNome: string;
  recompensaId: number;
  recompensa: string;
  custoPontos: number;
  status: string;
  justificativa?: string;
  analisadoEm?: string;
  criadoEm: string;
}

export interface Anexo {
  id: number;
  nomeOriginal: string;
  contentType: string;
  tamanhoBytes: number;
  criadoEm: string;
}

export interface HistoricoSolicitacao {
  id: number;
  autor: string;
  statusAnterior?: string;
  statusNovo?: string;
  mensagem?: string;
  visivelCidadao: boolean;
  criadoEm: string;
}

export interface Solicitacao {
  id: number;
  protocolo: string;
  tipo: string;
  titulo: string;
  descricao: string;
  bairroId?: number;
  bairro?: string;
  pontoId?: number;
  ponto?: string;
  endereco?: string;
  prioridade: string;
  classificacao?: string;
  status: string;
  responsavelId?: number;
  responsavel?: string;
  solicitante?: string;
  criadoEm: string;
  atualizadoEm: string;
  anexos: Anexo[];
  historico: HistoricoSolicitacao[];
}

export interface Notificacao {
  id: number;
  titulo: string;
  mensagem: string;
  link?: string;
  lida: boolean;
  criadoEm: string;
}

export interface MeusDados {
  id: number;
  nome: string;
  email: string;
  cpfMascarado?: string;
  telefone?: string;
  bairroId?: number;
  bairro?: string;
  endereco?: string;
  emailConfirmado: boolean;
  tipo: string;
  perfis: string[];
  criadoEm: string;
}

export interface ResumoCidadao {
  saldo: number;
  entregasPendentes: number;
  entregasAprovadas: number;
  entregasRecusadas: number;
  notificacoesNaoLidas: number;
}

export interface Participacao {
  id: number;
  campanhaId: number;
  campanha: string;
  usuarioId: number;
  usuarioNome: string;
  status: string;
  confirmadoEm?: string;
  criadoEm: string;
}
