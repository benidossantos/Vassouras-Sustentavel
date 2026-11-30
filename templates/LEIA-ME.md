# Templates oficiais de importação

Cada tipo de planilha possui uma versão **XLSX** (aba `dados` + aba `instrucoes` com descrição, obrigatoriedade e
exemplo de cada coluna) e uma versão **CSV** (UTF-8, separador `;`). As mesmas versões podem ser baixadas no painel
(*Importação de planilhas*), sempre atualizadas com o sistema.

| Tipo | Arquivo | Identificador de negócio | Depende de |
|---|---|---|---|
| Bairros | template-bairros | `codigo_bairro` | — |
| Materiais | template-materiais | `codigo_material` | — |
| Pontos de entrega | template-pontos-entrega | `codigo_pev` | `codigo_bairro` |
| Materiais aceitos por ponto | template-ponto-materiais | `codigo_pev` + `codigo_material` | pontos, materiais |
| Veículos | template-veiculos | `codigo_veiculo` | — |
| Equipes | template-equipes | `codigo_equipe` | — |
| Rotas | template-rotas | `codigo_rota` | `codigos_bairros` (lista separada por `;`) |
| Programações de coleta | template-programacoes | `codigo_programacao` | `codigo_rota`, `codigo_equipe`, `codigo_veiculo`, `codigos_materiais` |
| Registros históricos de coleta e pesagem | template-registros-coleta | `codigo_registro` | `codigo_material`, `codigo_rota`, `codigo_bairro`, `codigo_pev` |

Regras:

- Não preencha IDs internos do banco: os relacionamentos usam os códigos acima.
- A linha de exemplo (códigos iniciados por `EXEMPLO`) é ignorada na importação; substitua-a pelos dados reais.
- Campos obrigatórios aparecem com cabeçalho verde no XLSX.
- Valores decimais aceitam ponto ou vírgula; datas em `AAAA-MM-DD` ou `DD/MM/AAAA`; horas em `HH:MM`.
- Registros já existentes podem ser atualizados (modo *inserir e atualizar*) ou preservados (modo *somente novos*).
  Nenhum registro é excluído por não constar na planilha.
- Listas (`codigos_bairros`, `codigos_materiais`) apenas **acrescentam** vínculos às tabelas associativas.
