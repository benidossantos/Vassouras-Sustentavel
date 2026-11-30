package br.vassouras.sustentavel.importacao;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static br.vassouras.sustentavel.importacao.Campo.*;

/** Catálogo de templates oficiais. Cada template corresponde a uma tabela do modelo relacional. */
public final class Templates {
    private Templates() {}

    private static final String[] SN = {"SIM", "NAO"};

    public static final Map<String, Template> TODOS = new LinkedHashMap<>();

    static {
        add(new Template("BAIRROS", "Bairros", "Bairros e localidades do município.", List.of("codigo_bairro"),
                List.of(texto("codigo_bairro", "Código único e estável do bairro definido pela Prefeitura.", true, 40, "EXEMPLO-CENTRO"),
                        texto("nome", "Nome oficial do bairro.", true, 120, "Centro"),
                        texto("regiao", "Região ou distrito.", false, 80, "Sede"),
                        enumerado("zona", "Zona.", false, "URBANA", "URBANA", "RURAL"),
                        tipo("latitude", Campo.Tipo.DECIMAL, "Latitude do centro do bairro (graus decimais, ponto como separador).", false, "-22.4039"),
                        tipo("longitude", Campo.Tipo.DECIMAL, "Longitude do centro do bairro.", false, "-43.6626"),
                        enumerado("ativo", "Situação.", false, "SIM", SN)),
                "select count(*) from bairros where codigo = :codigo_bairro",
                "insert into bairros (codigo, nome, regiao, zona, latitude, longitude, ativo) values (:codigo_bairro, :nome, :regiao, coalesce(:zona, 'URBANA'), :latitude, :longitude, coalesce(:ativo, true)) " +
                "on conflict (codigo) {CONFLITO}",
                "do update set nome = excluded.nome, regiao = excluded.regiao, zona = excluded.zona, latitude = excluded.latitude, longitude = excluded.longitude, ativo = excluded.ativo, atualizado_em = now()",
                Map.of()));

        add(new Template("MATERIAIS", "Materiais", "Materiais e resíduos aceitos pela coleta.", List.of("codigo_material"),
                List.of(texto("codigo_material", "Código único do material.", true, 40, "EXEMPLO-PAPEL"),
                        texto("nome", "Nome do material.", true, 120, "Papel e papelão"),
                        enumerado("categoria", "Categoria do resíduo.", true, "RECICLAVEL_SECO", "RECICLAVEL_SECO", "ORGANICO", "PERIGOSO", "ELETRONICO", "OLEO", "VOLUMOSO", "OUTRO"),
                        enumerado("unidade_medida", "Unidade de medida.", true, "KG", "KG", "LITRO", "UNIDADE"),
                        texto("descricao", "Descrição.", false, 1000, "Jornais, revistas, caixas"),
                        texto("orientacoes_descarte", "Orientações de descarte.", false, 5000, "Desmonte as caixas e mantenha secas."),
                        texto("palavras_chave", "Termos para a busca 'Onde descartar?'.", false, 500, "caixa, jornal, revista"),
                        enumerado("ativo", "Situação.", false, "SIM", SN)),
                "select count(*) from materiais where codigo = :codigo_material",
                "insert into materiais (codigo, nome, categoria, unidade_medida, descricao, orientacoes_descarte, palavras_chave, ativo) values " +
                "(:codigo_material, :nome, :categoria, :unidade_medida, :descricao, :orientacoes_descarte, :palavras_chave, coalesce(:ativo, true)) on conflict (codigo) {CONFLITO}",
                "do update set nome = excluded.nome, categoria = excluded.categoria, unidade_medida = excluded.unidade_medida, descricao = excluded.descricao, " +
                "orientacoes_descarte = excluded.orientacoes_descarte, palavras_chave = excluded.palavras_chave, ativo = excluded.ativo, atualizado_em = now()",
                Map.of()));

        add(new Template("PONTOS_ENTREGA", "Pontos de entrega (PEV)", "Locais oficiais de entrega voluntária.", List.of("codigo_pev"),
                List.of(texto("codigo_pev", "Código único do ponto de entrega.", true, 40, "EXEMPLO-PEV-001"),
                        texto("nome", "Nome do ponto.", true, 150, "PEV Praça Barão de Campo Belo"),
                        enumerado("tipo", "Tipo do ponto.", false, "PEV", "PEV", "ECOPONTO", "COOPERATIVA", "PARCEIRO", "PREDIO_PUBLICO"),
                        texto("endereco", "Endereço completo.", true, 255, "Praça Barão de Campo Belo, s/n"),
                        referencia("codigo_bairro", "bairros", "Código do bairro (template de bairros).", true, "EXEMPLO-CENTRO"),
                        tipo("latitude", Campo.Tipo.DECIMAL, "Latitude (graus decimais).", true, "-22.4039"),
                        tipo("longitude", Campo.Tipo.DECIMAL, "Longitude (graus decimais).", true, "-43.6626"),
                        tipo("raio_metros", Campo.Tipo.INTEIRO, "Raio permitido para registro por geolocalização (10 a 5000).", false, "100"),
                        texto("horario_funcionamento", "Horário de funcionamento.", false, 255, "Seg a sex, 8h às 17h"),
                        texto("telefone", "Telefone de contato.", false, 20, "2424710000"),
                        texto("responsavel", "Responsável pelo ponto.", false, 150, "Secretaria de Meio Ambiente"),
                        enumerado("modo_validacao", "Como as entregas são validadas.", false, "FUNCIONARIO", "FUNCIONARIO", "PESAGEM"),
                        enumerado("status", "Situação.", false, "ATIVO", "ATIVO", "INATIVO", "MANUTENCAO"),
                        texto("descricao", "Descrição ou observações.", false, 1000, "")),
                "select count(*) from pontos_entrega where codigo = :codigo_pev",
                "insert into pontos_entrega (codigo, nome, tipo, endereco, bairro_id, latitude, longitude, raio_metros, horario_funcionamento, telefone, responsavel, modo_validacao, status, descricao, qr_token) " +
                "values (:codigo_pev, :nome, coalesce(:tipo, 'PEV'), :endereco, (select id from bairros where codigo = :codigo_bairro), :latitude, :longitude, coalesce(:raio_metros, 100), " +
                ":horario_funcionamento, :telefone, :responsavel, coalesce(:modo_validacao, 'FUNCIONARIO'), coalesce(:status, 'ATIVO'), :descricao, replace(gen_random_uuid()::text, '-', '')) on conflict (codigo) {CONFLITO}",
                "do update set nome = excluded.nome, tipo = excluded.tipo, endereco = excluded.endereco, bairro_id = excluded.bairro_id, latitude = excluded.latitude, longitude = excluded.longitude, " +
                "raio_metros = excluded.raio_metros, horario_funcionamento = excluded.horario_funcionamento, telefone = excluded.telefone, responsavel = excluded.responsavel, " +
                "modo_validacao = excluded.modo_validacao, status = excluded.status, descricao = excluded.descricao, atualizado_em = now()",
                Map.of()));

        add(new Template("PONTO_MATERIAIS", "Materiais aceitos por ponto", "Vínculo entre pontos de entrega e materiais aceitos (tabela ponto_materiais).",
                List.of("codigo_pev", "codigo_material"),
                List.of(referencia("codigo_pev", "pontos_entrega", "Código do ponto de entrega.", true, "EXEMPLO-PEV-001"),
                        referencia("codigo_material", "materiais", "Código do material aceito.", true, "EXEMPLO-PAPEL"),
                        texto("observacao", "Observação específica (ex.: limite por entrega).", false, 255, "Somente caixas desmontadas")),
                "select count(*) from ponto_materiais pm join pontos_entrega p on p.id = pm.ponto_id join materiais m on m.id = pm.material_id where p.codigo = :codigo_pev and m.codigo = :codigo_material",
                "insert into ponto_materiais (ponto_id, material_id, observacao) select p.id, m.id, :observacao from pontos_entrega p, materiais m " +
                "where p.codigo = :codigo_pev and m.codigo = :codigo_material on conflict (ponto_id, material_id) {CONFLITO}",
                "do update set observacao = excluded.observacao",
                Map.of()));

        add(new Template("VEICULOS", "Veículos", "Veículos da coleta seletiva.", List.of("codigo_veiculo"),
                List.of(texto("codigo_veiculo", "Código único do veículo.", true, 40, "EXEMPLO-VEI-01"),
                        texto("placa", "Placa (padrão antigo ou Mercosul).", true, 10, "ABC1D23"),
                        texto("modelo", "Modelo.", false, 120, "Caminhão baú"),
                        texto("tipo", "Tipo.", false, 60, "Coleta seletiva"),
                        tipo("capacidade_kg", Campo.Tipo.DECIMAL, "Capacidade em kg.", false, "4000"),
                        enumerado("ativo", "Situação.", false, "SIM", SN)),
                "select count(*) from veiculos where codigo = :codigo_veiculo",
                "insert into veiculos (codigo, placa, modelo, tipo, capacidade_kg, ativo) values (:codigo_veiculo, :placa, :modelo, :tipo, :capacidade_kg, coalesce(:ativo, true)) on conflict (codigo) {CONFLITO}",
                "do update set placa = excluded.placa, modelo = excluded.modelo, tipo = excluded.tipo, capacidade_kg = excluded.capacidade_kg, ativo = excluded.ativo",
                Map.of()));

        add(new Template("EQUIPES", "Equipes", "Equipes da coleta.", List.of("codigo_equipe"),
                List.of(texto("codigo_equipe", "Código único da equipe.", true, 40, "EXEMPLO-EQ-01"),
                        texto("nome", "Nome da equipe.", true, 120, "Equipe Centro"),
                        texto("responsavel", "Responsável.", false, 150, "Encarregado da coleta"),
                        texto("telefone", "Telefone.", false, 20, ""),
                        tipo("quantidade_membros", Campo.Tipo.INTEIRO, "Quantidade de membros.", false, "4"),
                        enumerado("ativo", "Situação.", false, "SIM", SN)),
                "select count(*) from equipes where codigo = :codigo_equipe",
                "insert into equipes (codigo, nome, responsavel, telefone, quantidade_membros, ativo) values (:codigo_equipe, :nome, :responsavel, :telefone, :quantidade_membros, coalesce(:ativo, true)) on conflict (codigo) {CONFLITO}",
                "do update set nome = excluded.nome, responsavel = excluded.responsavel, telefone = excluded.telefone, quantidade_membros = excluded.quantidade_membros, ativo = excluded.ativo",
                Map.of()));

        add(new Template("ROTAS", "Rotas", "Rotas da coleta seletiva e bairros atendidos (tabela rota_bairros).", List.of("codigo_rota"),
                List.of(texto("codigo_rota", "Código único da rota.", true, 40, "EXEMPLO-ROTA-01"),
                        texto("nome", "Nome da rota.", true, 150, "Rota Centro"),
                        enumerado("tipo_coleta", "Tipo de coleta.", false, "SELETIVA", "SELETIVA", "ORGANICA", "ESPECIAL", "VOLUMOSOS"),
                        texto("descricao", "Descrição do trajeto.", false, 1000, ""),
                        listaReferencias("codigos_bairros", "bairros", "Bairros atendidos pela rota (vínculos são adicionados; nenhum vínculo existente é removido).", "EXEMPLO-CENTRO"),
                        enumerado("ativo", "Situação.", false, "SIM", SN)),
                "select count(*) from rotas where codigo = :codigo_rota",
                "insert into rotas (codigo, nome, tipo_coleta, descricao, ativo) values (:codigo_rota, :nome, coalesce(:tipo_coleta, 'SELETIVA'), :descricao, coalesce(:ativo, true)) on conflict (codigo) {CONFLITO}",
                "do update set nome = excluded.nome, tipo_coleta = excluded.tipo_coleta, descricao = excluded.descricao, ativo = excluded.ativo, atualizado_em = now()",
                Map.of("codigos_bairros", "insert into rota_bairros (rota_id, bairro_id) select r.id, b.id from rotas r, bairros b where r.codigo = :codigo_rota and b.codigo = :item on conflict do nothing")));

        add(new Template("PROGRAMACOES", "Programações de coleta", "Dias e horários da coleta por rota (tabela programacao_materiais para materiais).", List.of("codigo_programacao"),
                List.of(texto("codigo_programacao", "Código único da programação.", true, 40, "EXEMPLO-PROG-01"),
                        referencia("codigo_rota", "rotas", "Código da rota.", true, "EXEMPLO-ROTA-01"),
                        tipo("dia_semana", Campo.Tipo.DIA_SEMANA, "Dia da semana: 1 (segunda) a 7 (domingo) ou SEG, TER, QUA, QUI, SEX, SAB, DOM.", true, "SEG"),
                        tipo("hora_inicio", Campo.Tipo.HORA, "Hora de início (HH:MM).", false, "08:00"),
                        tipo("hora_fim", Campo.Tipo.HORA, "Hora de término (HH:MM).", false, "12:00"),
                        referencia("codigo_equipe", "equipes", "Código da equipe.", false, "EXEMPLO-EQ-01"),
                        referencia("codigo_veiculo", "veiculos", "Código do veículo.", false, "EXEMPLO-VEI-01"),
                        enumerado("status", "Situação.", false, "ATIVA", "ATIVA", "SUSPENSA", "ALTERADA", "ENCERRADA"),
                        texto("observacao", "Observação exibida ao cidadão.", false, 500, ""),
                        listaReferencias("codigos_materiais", "materiais", "Materiais recolhidos.", "EXEMPLO-PAPEL")),
                "select count(*) from programacoes_coleta where codigo = :codigo_programacao",
                "insert into programacoes_coleta (codigo, rota_id, dia_semana, hora_inicio, hora_fim, equipe_id, veiculo_id, status, observacao) values (:codigo_programacao, " +
                "(select id from rotas where codigo = :codigo_rota), :dia_semana, :hora_inicio, :hora_fim, (select id from equipes where codigo = :codigo_equipe), " +
                "(select id from veiculos where codigo = :codigo_veiculo), coalesce(:status, 'ATIVA'), :observacao) on conflict (codigo) {CONFLITO}",
                "do update set rota_id = excluded.rota_id, dia_semana = excluded.dia_semana, hora_inicio = excluded.hora_inicio, hora_fim = excluded.hora_fim, equipe_id = excluded.equipe_id, " +
                "veiculo_id = excluded.veiculo_id, status = excluded.status, observacao = excluded.observacao, atualizado_em = now()",
                Map.of("codigos_materiais", "insert into programacao_materiais (programacao_id, material_id) select p.id, m.id from programacoes_coleta p, materiais m where p.codigo = :codigo_programacao and m.codigo = :item on conflict do nothing")));

        add(new Template("REGISTROS_COLETA", "Registros históricos de coleta e pesagem", "Quantidades coletadas/pesadas por data, rota, bairro, ponto e material.", List.of("codigo_registro"),
                List.of(texto("codigo_registro", "Código único do registro (ex.: número do ticket de pesagem).", true, 60, "EXEMPLO-REG-0001"),
                        tipo("data_coleta", Campo.Tipo.DATA, "Data (AAAA-MM-DD ou DD/MM/AAAA).", true, "2026-01-15"),
                        referencia("codigo_material", "materiais", "Código do material.", true, "EXEMPLO-PAPEL"),
                        tipo("quantidade", Campo.Tipo.DECIMAL, "Quantidade na unidade do material.", true, "125.5"),
                        enumerado("tipo_quantidade", "Natureza da quantidade.", false, "PESADA", "DECLARADA", "VALIDADA", "PESADA"),
                        referencia("codigo_rota", "rotas", "Código da rota.", false, "EXEMPLO-ROTA-01"),
                        referencia("codigo_bairro", "bairros", "Código do bairro.", false, "EXEMPLO-CENTRO"),
                        referencia("codigo_pev", "pontos_entrega", "Código do ponto de entrega.", false, ""),
                        texto("observacao", "Observação.", false, 500, "")),
                "select count(*) from registros_coleta where codigo = :codigo_registro",
                "insert into registros_coleta (codigo, data_coleta, material_id, quantidade, tipo_quantidade, rota_id, bairro_id, ponto_id, origem, observacao) values (:codigo_registro, :data_coleta, " +
                "(select id from materiais where codigo = :codigo_material), :quantidade, coalesce(:tipo_quantidade, 'PESADA'), (select id from rotas where codigo = :codigo_rota), " +
                "(select id from bairros where codigo = :codigo_bairro), (select id from pontos_entrega where codigo = :codigo_pev), 'IMPORTACAO', :observacao) on conflict (codigo) {CONFLITO}",
                "do update set data_coleta = excluded.data_coleta, material_id = excluded.material_id, quantidade = excluded.quantidade, tipo_quantidade = excluded.tipo_quantidade, " +
                "rota_id = excluded.rota_id, bairro_id = excluded.bairro_id, ponto_id = excluded.ponto_id, observacao = excluded.observacao",
                Map.of()));
    }

    private static void add(Template t) {
        TODOS.put(t.tipo(), t);
    }
}
