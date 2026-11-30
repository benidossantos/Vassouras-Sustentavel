import { Link } from 'react-router-dom';

export function Rodape() {
  return (
    <footer className="rodape">
      <div className="container">
        <div className="grade grade-4">
          <div>
            <div className="marca-rodape">
              <img src="/images/marca/brasao-prefeitura-branco.png" alt="Brasão de Vassouras" width={64} height={64} />
              <div>
                <strong style={{ color: '#fff', fontFamily: 'var(--fonte-titulo)', fontSize: '1.1rem' }}>Vassouras Sustentável</strong>
                <div>Prefeitura Municipal de Vassouras</div>
              </div>
            </div>
            <p>Plataforma de gestão da coleta seletiva, do descarte correto de resíduos, da educação ambiental e do incentivo à reciclagem no município de Vassouras/RJ.</p>
          </div>
          <div>
            <h3>Serviços</h3>
            <ul>
              <li><Link to="/onde-descartar">Onde descartar?</Link></li>
              <li><Link to="/mapa">Mapa de pontos de entrega</Link></li>
              <li><Link to="/coleta-seletiva">Dias e horários da coleta</Link></li>
              <li><Link to="/registrar-entrega">Registrar entrega</Link></li>
              <li><Link to="/minha-conta/solicitacoes/nova">Abrir solicitação</Link></li>
            </ul>
          </div>
          <div>
            <h3>Participe</h3>
            <ul>
              <li><Link to="/cadastro">Criar conta</Link></li>
              <li><Link to="/recompensas">Pontos e recompensas</Link></li>
              <li><Link to="/campanhas">Campanhas ambientais</Link></li>
              <li><Link to="/noticias">Notícias e educação ambiental</Link></li>
            </ul>
          </div>
          <div>
            <h3>Institucional</h3>
            <ul>
              <li><a href="https://www.vassouras.rj.gov.br/" target="_blank" rel="noopener noreferrer">Portal da Prefeitura de Vassouras</a></li>
              <li><a href="https://www.turismo.rj.gov.br/" target="_blank" rel="noopener noreferrer">Turismo RJ</a></li>
              <li><Link to="/privacidade">Política de privacidade (LGPD)</Link></li>
              <li><Link to="/termos">Termos de uso</Link></li>
              <li><Link to="/contato">Contato e atendimento</Link></li>
            </ul>
          </div>
        </div>
        <div className="base">
          <span>© {new Date().getFullYear()} Prefeitura Municipal de Vassouras · Vassouras Sustentável</span>
          <span>Fotografias: Wikimedia Commons (CC BY / CC BY-SA). <Link to="/creditos">Créditos das imagens</Link></span>
        </div>
      </div>
    </footer>
  );
}
