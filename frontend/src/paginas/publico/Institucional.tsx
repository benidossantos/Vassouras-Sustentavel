import { Link } from 'react-router-dom';
import { CabecalhoPagina } from '../../componentes/Ui';

export function Privacidade() {
  return (
    <>
      <CabecalhoPagina titulo="Política de privacidade" descricao="Como a plataforma Vassouras Sustentável trata seus dados pessoais, em conformidade com a Lei Geral de Proteção de Dados (Lei nº 13.709/2018)." />
      <div className="container conteudo-pagina" style={{ maxWidth: 860 }}>
        <div className="alerta alerta-info">Texto-base elaborado para a plataforma. A versão oficial deve ser revisada e aprovada pela Prefeitura e pelo Encarregado de Dados (DPO) do município.</div>
        <h2>1. Controlador</h2>
        <p>Prefeitura Municipal de Vassouras/RJ, responsável pela política pública de gestão de resíduos e pela plataforma.</p>
        <h2>2. Dados coletados</h2>
        <ul>
          <li><strong>Cadastro:</strong> nome completo, CPF, e-mail, telefone, bairro e, quando necessário, endereço.</li>
          <li><strong>Uso da plataforma:</strong> entregas registradas, localização no momento do registro (somente com sua autorização), pontuação, resgates, solicitações e anexos enviados.</li>
          <li><strong>Segurança:</strong> data, hora e endereço IP de operações relevantes, para prevenção de fraudes.</li>
        </ul>
        <h2>3. Finalidades</h2>
        <p>Identificar o participante e evitar contas duplicadas (CPF), validar entregas e prevenir fraudes, creditar pontos e recompensas, responder solicitações, enviar comunicações sobre sua conta e produzir indicadores ambientais agregados.</p>
        <h2>4. Base legal</h2>
        <p>Execução de políticas públicas (art. 7º, III, e art. 23 da LGPD) e consentimento para funcionalidades opcionais, como o uso da localização e da câmera.</p>
        <h2>5. Proteção</h2>
        <p>O CPF é armazenado de forma cifrada e exibido apenas mascarado. Senhas são guardadas com hash criptográfico (BCrypt). O acesso de funcionários é restrito por perfil e todas as operações administrativas são auditadas. Relatórios públicos não contêm dados pessoais.</p>
        <h2>6. Compartilhamento</h2>
        <p>Não vendemos dados. Parceiros de recompensas recebem apenas o necessário para entregar o benefício resgatado.</p>
        <h2>7. Seus direitos</h2>
        <p>Você pode consultar e corrigir seus dados em <Link to="/minha-conta/dados">Minha conta</Link> e solicitar informações, portabilidade ou eliminação pelos canais de atendimento da Prefeitura, observadas as obrigações legais de guarda.</p>
        <h2>8. Retenção</h2>
        <p>Os dados são mantidos enquanto a conta estiver ativa e pelo prazo necessário ao cumprimento de obrigações legais e de auditoria da política pública.</p>
      </div>
    </>
  );
}

export function Termos() {
  return (
    <>
      <CabecalhoPagina titulo="Termos de uso" />
      <div className="container conteudo-pagina" style={{ maxWidth: 860 }}>
        <div className="alerta alerta-info">Texto-base sujeito à aprovação da Prefeitura.</div>
        <ul className="lista-icones">
          <li>O cadastro é pessoal e intransferível; cada CPF e e-mail pode ser usado em uma única conta.</li>
          <li>As entregas registradas devem corresponder a materiais efetivamente entregues no ponto informado.</li>
          <li>O QR Code identifica o ponto, mas não garante pontos: toda entrega passa por validação.</li>
          <li>Registros suspeitos podem ser revisados, recusados ou estornados, e a conta pode ter os registros bloqueados temporariamente.</li>
          <li>As regras de pontuação, limites, validade e recompensas são definidas pela Prefeitura e podem ser alteradas, preservando os lançamentos já realizados.</li>
          <li>Benefícios municipais dependem de regulamentação própria.</li>
        </ul>
      </div>
    </>
  );
}

export function Contato() {
  return (
    <>
      <CabecalhoPagina titulo="Contato e atendimento" />
      <div className="container conteudo-pagina" style={{ maxWidth: 860 }}>
        <p>Para dúvidas sobre a coleta seletiva, pontos de entrega e a plataforma, utilize os canais oficiais da Prefeitura Municipal de Vassouras, disponíveis no <a href="https://www.vassouras.rj.gov.br/" target="_blank" rel="noopener noreferrer">portal oficial</a>.</p>
        <p>Ocorrências ambientais e sugestões podem ser registradas diretamente pela plataforma, com número de protocolo: <Link to="/minha-conta/solicitacoes/nova">abrir solicitação</Link>.</p>
        <div className="alerta alerta-aviso">Telefones, e-mails e endereços de atendimento da Secretaria responsável devem ser informados pela Prefeitura para publicação nesta página.</div>
      </div>
    </>
  );
}

export function Creditos() {
  const itens = [
    ['Praça Barão de Campo Belo', 'PedroBDoprattsen', 'CC BY-SA 4.0'],
    ['Praça Barão de Campo Belo (2)', 'Zephynelsson Von', 'CC BY-SA 3.0'],
    ['Laguinho na Praça Barão de Campo Belo', 'Eduardo P', 'CC BY-SA 3.0'],
    ['Igreja Matriz de Nossa Senhora da Conceição', 'Halley Pacheco de Oliveira', 'CC BY-SA 3.0'],
    ['Museu Casa da Hera', 'Ministério da Cultura', 'CC BY 2.0'],
    ['Bambuzal do Museu Casa da Hera', 'Filipo Tardim', 'CC BY-SA 4.0'],
    ['Estação Ferroviária de Vassouras', 'Filipo Tardim', 'CC BY-SA 4.0'],
    ['Fazenda histórica do ciclo do café', 'Angélica Cardoso Marinho Feijó', 'CC BY-SA 4.0'],
    ['Fazenda Piedade', 'Autor desconhecido', 'Domínio público'],
  ];
  return (
    <>
      <CabecalhoPagina titulo="Créditos das imagens" />
      <div className="container conteudo-pagina" style={{ maxWidth: 900 }}>
        <p>As fotografias foram obtidas no Wikimedia Commons e são utilizadas conforme as respectivas licenças livres.</p>
        <div className="tabela-wrap"><table className="tabela"><thead><tr><th>Imagem</th><th>Autor</th><th>Licença</th></tr></thead>
          <tbody>{itens.map((i) => <tr key={i[0]}><td>{i[0]}</td><td>{i[1]}</td><td>{i[2]}</td></tr>)}</tbody></table></div>
        <p style={{ marginTop: 16 }}>Logotipo e brasão: Prefeitura Municipal de Vassouras. Mapas: © colaboradores do OpenStreetMap.</p>
      </div>
    </>
  );
}

export function NaoEncontrado() {
  return (
    <div className="container conteudo-pagina centro">
      <h1>Página não encontrada</h1>
      <p>O endereço acessado não existe ou foi alterado.</p>
      <Link to="/" className="botao">Ir para a página inicial</Link>
    </div>
  );
}

export function AcessoNegado() {
  return (
    <div className="container conteudo-pagina centro">
      <h1>Acesso não permitido</h1>
      <p>Seu perfil não tem permissão para acessar esta área.</p>
      <Link to="/" className="botao">Voltar</Link>
    </div>
  );
}
