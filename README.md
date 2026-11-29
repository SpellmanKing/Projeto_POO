# Banco de Alimentos – Controle de Doações

Sistema desktop em Java (Swing + PostgreSQL) para uma ONG registrar doações de alimentos e
decidir **o que distribuir primeiro**, antes que estrague.

| | |
|---|---|
| **Integrantes** | _NOME 1_ e _NOME 2_ |
| **Tema** | Banco de alimentos (doações e fila de distribuição) |
| **Banco** | PostgreSQL 17 no [Neon](https://neon.tech) (cópia local como plano B) |
| **Java** | 17 (testado com Temurin 17.0.21) |
| **Build** | Maven 3.9+ (dependências: driver PostgreSQL e FlatLaf, baixados automaticamente) |
| **Repositório** | _LINK DO GIT_ |

O projeto foi escrito do zero (não partiu do projeto-base do professor).

## Como executar

1. **Criar o banco:** no Neon, abra *SQL Editor* e rode o conteúdo de `banco.sql`
   (cria as tabelas `doacao` e `item` e insere dados de exemplo).
2. **Configurar a conexão:** copie `config.exemplo.properties` para `config.properties`
   (na mesma pasta do `pom.xml`) e preencha `db.url`, `db.usuario` e `db.senha`.
   O Neon mostra a conexão como `postgresql://USUARIO:SENHA@HOST/neondb?sslmode=require`; para o JDBC use
   `db.url=jdbc:postgresql://HOST/neondb?sslmode=require` e coloque usuário e senha nas outras chaves.
3. **Rodar:**
   ```
   mvn compile exec:java
   ```
   Na primeira vez o Maven baixa o driver do PostgreSQL. Se o Neon estiver "dormindo",
   a primeira conexão leva alguns segundos.

**Plano B (sem internet):** rode o mesmo `banco.sql` em um PostgreSQL local e troque o
`db.url` para `jdbc:postgresql://localhost:5432/banco_alimentos`.

## Funcionalidades

- **Início:** painel com indicadores (doações, unidades, itens urgentes, vencidos), gráfico de rosca
  do estoque por tipo (desenhado com `Graphics2D`), itens que vencem em até 3 dias e
  ranking dos maiores doadores (**consulta com GROUP BY**).
- **Doações:** cadastra uma doação com vários itens de uma vez (gravação em **transação**),
  altera o doador, exclui (os itens vão junto) e lista.
- **Estoque:** lista todos os itens com o nome do doador (**consulta com JOIN**), filtra por
  texto, inclui item em uma doação existente, altera e exclui itens.
- **Fila de distribuição:** ordena os itens pela prioridade que **cada tipo calcula do seu
  jeito** (polimorfismo), com uma barra colorida de prioridade e etiquetas de situação.
  Permite **distribuir** (dar saída de) unidades do item selecionado e **descartar vencidos**.
- **Menu lateral:** navegação entre as páginas, data e estado da conexão com o banco
  (botão "Testar conexão").
- **Visual:** tema [FlatLaf](https://www.formdev.com/flatlaf/) (um Look and Feel para Swing)
  mais componentes desenhados à mão com `Graphics2D`: menu lateral em degradê, ícones
  (`Icone implements Icon`), cartões de indicadores em degradê, gráfico de rosca, barra de
  prioridade e etiquetas nas tabelas (`Celulas`, que implementam `TableCellRenderer`).
  Cores, botões e cartões padronizados ficam na classe `view.Tema`.
- **Cuidados de uso:** janela maximizada (projetor); campo inválido ganha contorno vermelho
  enquanto se digita; aviso ao fechar com itens digitados e não salvos.

### Regras de negócio
- Item que **já estava vencido quando a doação chegou** é recusado (`DoacaoInvalidaException`).
- Quantidade entre 1 e 10.000; descrição e doador obrigatórios; data de recebimento não pode ser futura.
- Perecível e não perecível exigem validade; higiene não tem validade.
- Na distribuição (`Item.retirar`), não se entrega mais do que há em estoque nem item vencido.
  Item que chega a zero unidades sai do banco.
- O mesmo produto não pode se repetir na mesma doação (índice único no banco) – é essa regra
  que dispara o **rollback** da transação.

### Prioridade de cada tipo (0 a 100)
| Tipo | Cálculo |
|---|---|
| Perecível | 100 − 5 × dias para vencer (mínimo 10); +10 se refrigerado |
| Não perecível | 70 − 1 por semana para vencer (mínimo 5) |
| Higiene | 5 fixo (não vence) |
| Qualquer vencido | 0 (vai para o fim: descartar) |

## Estrutura

```
src/main/java
├── app/        Principal                         (abre a tela)
├── model/      Priorizavel (interface)
│               Item (abstrata) ← Perecivel, NaoPerecivel, Higiene
│               Doacao (composição: tem List<Item>)
│               FilaDistribuicao (laço polimórfico), LinhaEstoque (linha do JOIN),
│               RankingDoador (linha do GROUP BY)
├── dao/        Dao<T> (interface), DoacaoDAO, ItemDAO, Conexao   ← único lugar com SQL
├── view/       TelaPrincipal, PainelInicio, PainelDoacoes, PainelEstoque, PainelFila,
│               MenuLateral, Icone, Celulas, FormularioItem, Mensagens, Tema (visual),
│               Recarregavel (interface)
└── exception/  DoacaoInvalidaException (regra de negócio), PersistenciaException (banco)
```

Tabelas: `doacao (id, doador, data_recebimento)` e
`item (id, doacao_id → doacao.id, tipo, descricao, quantidade, validade, refrigerado)`.

## Onde está cada requisito

| Item | Onde |
|---|---|
| A1 Encapsulamento | `Item`: atributos `private`; `setDescricao` e `setQuantidade` validam; `validade` é `final` e não tem setter (justificativa no comentário). Em `Doacao`, `dataRecebimento` também não tem setter |
| A2 Construtores que validam | `Item`, `Perecivel` (`exigirValidade`), `Doacao` |
| A3 Herança com `super(...)` | `Perecivel`, `NaoPerecivel`, `Higiene` estendem `Item` |
| A4 `@Override` + polimorfismo | `calcularPrioridade()` nas 3 subclasses; laço em `FilaDistribuicao.calcularResumo()` sobre `List<Item>` |
| A5 Classe abstrata | `Item` (`getTipo()` abstrato; `calcularPrioridade()` herdado da interface sem implementação) |
| A6 Interface | `Priorizavel` (implementada pelas 3 subclasses). Extras: `Dao<T>` e `Recarregavel` |
| A7 Composição | `Doacao` tem `List<Item>`; no banco, `ON DELETE CASCADE` |
| A8 Exceção personalizada | `DoacaoInvalidaException` lançada em `Doacao.validarItem()` e nos construtores; capturada nos painéis e mostrada por `Mensagens.regra()` |
| A9 Banco | `banco.sql` (2 tabelas, FK `item.doacao_id`); SQL só em `dao/` com `PreparedStatement` |
| A10 Inserir/listar/excluir pela tela | Aba Doações |
| E3 Alterar todas as entidades | Doação: "Alterar doador"; Item: aba Estoque "Alterar item" |
| E4 JOIN na tela | `ItemDAO.SQL_ESTOQUE` → abas Estoque, Fila e Início (também `DoacaoDAO.SQL_RANKING` com GROUP BY) |
| E5 Transação | `DoacaoDAO.salvar()`: `setAutoCommit(false)`, `commit()`, `rollback()` |

## Roteiro da demonstração (ao vivo)

1. **Inserir:** aba Doações → doador "Mercado Central", adicionar *Iogurte* (perecível, vence
   amanhã, refrigerado) e *Arroz 5kg* → Salvar. Ir para a aba **Fila**: o iogurte aparece no topo, em vermelho.
2. **Regra violada:** adicionar um item com validade de ontem → mensagem da `DoacaoInvalidaException`.
   Digitar "abc" na quantidade → o campo fica vermelho.
3. **Rollback:** nova doação com *Arroz* e de novo *arroz* → Salvar → erro "produto repetido"
   e a doação **não aparece** na lista (a primeira inserção foi desfeita).
4. **Distribuir:** na Fila, selecionar o iogurte, digitar 30 (há 24) → mensagem da regra;
   digitar 10 → restam 14. Depois "Descartar vencidos" remove o queijo vencido. A aba Início
   atualiza os números.
5. **Alterar e excluir:** alterar o doador; na aba Estoque alterar a quantidade de um item;
   excluir uma doação e mostrar que os itens sumiram do estoque.
6. **Persistência:** fechar e abrir o sistema; os dados continuam lá.

## Declaração de uso de IA

Usamos o Claude (Anthropic) como apoio para _[descrever: estrutura inicial do código, revisão, …]_.
Todo o código foi lido, testado e explicado pelos integrantes; _[descrever o que foi alterado/revisado]_.
