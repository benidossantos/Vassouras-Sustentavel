# Dependências de informações e infraestrutura da Prefeitura

A plataforma está funcional, mas alguns itens dependem de dados ou decisões oficiais. A estrutura necessária já
está implementada; nenhuma informação oficial foi inventada (os dados de demonstração são marcados como fictícios).

| Item | Situação na plataforma | O que a Prefeitura precisa fornecer |
|---|---|---|
| Lista oficial de bairros e localidades | Cadastro e template `BAIRROS` prontos | Planilha com códigos e nomes oficiais |
| Pontos de entrega oficiais (endereços, coordenadas, horários, responsáveis) | Cadastro, mapa, QR Code e template `PONTOS_ENTREGA` prontos | Relação dos pontos e materiais aceitos (`PONTO_MATERIAIS`) |
| Rotas, dias e horários da coleta seletiva, equipes e veículos | Cadastro, consulta pública, comunicados e templates prontos | Programação oficial |
| Regras de pontuação (pontos por material, limites, validade) | Totalmente configurável no painel | Definição dos valores e vigência |
| Recompensas, parceiros e estoque | Cadastro, resgate, aprovação e cancelamento prontos | Catálogo e convênios com parceiros |
| Benefícios municipais/incentivos fiscais | Tipo `BENEFICIO_MUNICIPAL` bloqueado até informar a norma (`regulamentacaoRef`) | Lei/decreto que regulamente o benefício |
| Validação por pesagem | Registro de pesagem e modo “pesagem obrigatória” por ponto | Definir quais pontos têm balança e equipe |
| SMTP institucional | Envio de e-mails configurável (`MAIL_*`) | Servidor SMTP, remetente e credenciais |
| Domínio e certificado HTTPS | Proxy Nginx pronto | Domínio oficial e certificado TLS (requisito para câmera/GPS em celulares) |
| Uso do logotipo e brasão | Arquivos incluídos em `frontend/public/images/marca` | Autorização formal da Assessoria de Comunicação e versões oficiais da marca |
| Política de privacidade e termos | Textos-base publicados | Revisão jurídica e do Encarregado de Dados (DPO) |
| Contatos de atendimento | Página “Contato” com aviso | Telefones, e-mails e endereços oficiais |
| Hospedagem, backup e retenção | Docker Compose, backup `.dump` e scripts | Infraestrutura, rotina e política de retenção |
| Integração com sistemas municipais (ex.: protocolo geral, ouvidoria) | Solicitações com protocolo próprio | APIs/credenciais, se houver integração desejada |
