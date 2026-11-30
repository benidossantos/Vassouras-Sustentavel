-- =====================================================================
-- Dados de referência (não fictícios): perfis de acesso e catálogo básico de materiais.
-- As orientações são de caráter educativo geral e podem ser editadas pela Prefeitura.
-- =====================================================================
INSERT INTO perfis (codigo, nome, descricao) VALUES
 ('ADMIN', 'Administrador geral', 'Acesso total, gestão de funcionários, auditoria, backup e dados pessoais'),
 ('GESTOR_AMBIENTAL', 'Gestor ambiental', 'Cadastros ambientais, pontos de entrega, coleta, pontuação, recompensas e importação'),
 ('OPERADOR_COLETA', 'Operador de coleta', 'Rotas, programações, equipes, veículos, comunicados e registros de coleta'),
 ('FISCAL', 'Fiscal / validador', 'Validação de entregas, pesagens, estornos e resgates'),
 ('GESTOR_CAMPANHAS', 'Gestor de campanhas e notícias', 'Notícias, campanhas e conteúdo da página inicial'),
 ('CIDADAO', 'Cidadão', 'Usuário cidadão da plataforma');

INSERT INTO materiais (codigo, nome, categoria, unidade_medida, descricao, orientacoes_descarte, palavras_chave) VALUES
 ('PAPEL', 'Papel e papelão', 'RECICLAVEL_SECO', 'KG',
  'Jornais, revistas, folhas, cadernos, caixas e embalagens de papelão.',
  'Mantenha o material limpo e seco. Desmonte as caixas para reduzir o volume. Papel engordurado, sujo de alimento, papel higiênico, guardanapo usado e papel carbono não são recicláveis.',
  'papel, papelao, caixa, jornal, revista, caderno, folha, envelope, embalagem longa vida'),
 ('PLASTICO', 'Plástico', 'RECICLAVEL_SECO', 'KG',
  'Garrafas PET, embalagens de produtos de limpeza e higiene, potes, sacolas e tampas.',
  'Esvazie e enxágue as embalagens para retirar restos de alimento ou produto. Amasse garrafas para economizar espaço. Embalagens metalizadas (salgadinho) e isopor sujo dependem de aceitação específica do ponto.',
  'plastico, pet, garrafa, pote, sacola, tampa, embalagem, frasco, shampoo, detergente'),
 ('VIDRO', 'Vidro', 'RECICLAVEL_SECO', 'KG',
  'Garrafas, potes e frascos de vidro.',
  'Enxágue e retire as tampas. Embrulhe vidros quebrados em jornal ou papelão e identifique como "vidro quebrado" para proteger quem coleta. Espelhos, vidros temperados, cerâmica e lâmpadas NÃO devem ser misturados ao vidro comum.',
  'vidro, garrafa, pote, frasco, conserva, cerveja, vinho'),
 ('METAL', 'Metal', 'RECICLAVEL_SECO', 'KG',
  'Latas de alumínio e aço, tampas, panelas sem cabo e pequenas sucatas.',
  'Enxágue as latas e amasse para reduzir volume. Latas de tinta, aerossóis e embalagens de produtos tóxicos exigem descarte especial.',
  'metal, lata, latinha, aluminio, aco, tampa, panela, sucata, ferro'),
 ('OLEO', 'Óleo de cozinha usado', 'OLEO', 'LITRO',
  'Óleo e gordura de fritura de uso doméstico.',
  'Espere esfriar, coe e armazene em garrafa PET bem fechada. Nunca descarte na pia, no ralo ou no solo: um litro de óleo pode contaminar milhares de litros de água e entupir a rede de esgoto.',
  'oleo, oleo de cozinha, gordura, fritura, azeite'),
 ('PILHAS', 'Pilhas e baterias', 'PERIGOSO', 'UNIDADE',
  'Pilhas comuns e alcalinas, baterias de celular, notebook e pequenos equipamentos.',
  'Não descarte no lixo comum: contêm metais pesados. Guarde em recipiente plástico seco e entregue em ponto que aceite pilhas e baterias. Baterias estufadas devem ser isoladas com fita nos polos.',
  'pilha, bateria, bateria de celular, pilha alcalina, carregador'),
 ('LAMPADAS', 'Lâmpadas', 'PERIGOSO', 'UNIDADE',
  'Lâmpadas fluorescentes, de LED e incandescentes.',
  'Lâmpadas fluorescentes contêm mercúrio: não quebre. Acondicione na embalagem original ou em papel e entregue somente em pontos que aceitam lâmpadas.',
  'lampada, fluorescente, led, mercurio, luz'),
 ('ELETRONICOS', 'Eletroeletrônicos', 'ELETRONICO', 'UNIDADE',
  'Celulares, computadores, monitores, cabos, pequenos eletrodomésticos.',
  'Apague seus dados pessoais antes de entregar celulares e computadores. Não desmonte equipamentos. Itens grandes (geladeira, fogão) podem exigir agendamento de recolhimento.',
  'eletronico, celular, computador, notebook, monitor, televisao, tv, cabo, impressora, eletrodomestico, lixo eletronico'),
 ('ORGANICO', 'Resíduos orgânicos', 'ORGANICO', 'KG',
  'Restos de frutas, verduras, legumes, cascas de ovo, borra de café e folhas secas.',
  'Separe dos recicláveis e evite plásticos misturados. Sempre que possível, faça compostagem doméstica. Carnes, laticínios e óleo atraem animais e não devem ir para compostagem caseira simples.',
  'organico, resto de comida, casca, fruta, verdura, borra de cafe, compostagem, poda, folha');
