<div align="center">

# 🥫 Banco de Alimentos

**Controle de doações e distribuição de alimentos para ONGs**
*O que vence primeiro, sai primeiro.*

![Java](https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Neon-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![Swing](https://img.shields.io/badge/Swing-FlatLaf-2E7D32?style=for-the-badge)
![Maven](https://img.shields.io/badge/Maven-3.9+-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)

<img src="docs/telas/inicio.png" alt="Painel geral do sistema" width="900">

</div>

---

## 📋 Sumário

- [Sobre o projeto](#-sobre-o-projeto)
- [Telas](#-telas)
- [Funcionalidades](#-funcionalidades)
- [Regras de negócio](#-regras-de-negócio)
- [Arquitetura](#-arquitetura)
- [Banco de dados](#-banco-de-dados)
- [Orientação a objetos no código](#-orientação-a-objetos-no-código)
- [Como executar](#-como-executar)
- [Roteiro de demonstração](#-roteiro-de-demonstração)
- [Autor](#-autor)

---

## 💡 Sobre o projeto

Bancos de alimentos e ONGs recebem doações todos os dias, muitas vezes controladas em papel ou
planilha. O resultado é desperdício: alimentos perecíveis vencem no estoque enquanto itens
duráveis são entregues primeiro.

O **Banco de Alimentos** registra cada doação e seus itens e monta automaticamente uma
**fila de distribuição por prioridade**: cada tipo de item calcula sua própria urgência a
partir da data de validade, e o sistema mostra o que precisa sair primeiro e o que já deve
ser descartado.

| | |
|---|---|
| **Disciplina** | Programação Orientada a Objetos — Projeto Integrador N2 |
| **Autor** | Calebe Ferreira |
| **Tema** | Banco de alimentos (doações e fila de distribuição) |
| **Linguagem** | Java 17 |
| **Interface** | Swing com tema FlatLaf |
| **Banco de dados** | PostgreSQL ([Neon](https://neon.tech)), acessado por JDBC |
| **Repositório** | [github.com/SpellmanKing/Projeto_POO](https://github.com/SpellmanKing/Projeto_POO) |

> O projeto foi desenvolvido do zero, sem partir do projeto-base da disciplina.

---

## 🖥️ Telas

<table>
  <tr>
    <td align="center"><b>Painel geral</b><br><img src="docs/telas/inicio.png" width="420"></td>
    <td align="center"><b>Doações</b><br><img src="docs/telas/doacoes.png" width="420"></td>
  </tr>
  <tr>
    <td align="center"><b>Estoque</b><br><img src="docs/telas/estoque.png" width="420"></td>
    <td align="center"><b>Fila de distribuição</b><br><img src="docs/telas/fila.png" width="420"></td>
  </tr>
</table>

---

## ✨ Funcionalidades

| Página | O que faz |
|---|---|
| 🏠 **Painel geral** | Indicadores do dia (doações, unidades, itens urgentes, vencidos), gráfico de rosca do estoque por tipo, itens que vencem em até 3 dias e ranking dos maiores doadores (consulta com `GROUP BY`). |
| ❤️ **Doações** | Cadastra uma doação com vários itens de uma só vez, gravados em **uma única transação**. Permite alterar o doador, excluir a doação (os itens vão junto) e listar. |
| 📦 **Estoque** | Lista todos os itens com o nome do doador (consulta com `JOIN`), com busca por texto e ordenação por coluna. Inclui, altera e exclui itens. |
| 📋 **Fila de distribuição** | Ordena os itens pela prioridade calculada por cada tipo (polimorfismo), com barra colorida de prioridade e etiqueta de situação. Permite **distribuir** unidades e **descartar vencidos**. |

**Experiência de uso**

- Menu lateral com ícones, indicador de conexão com o banco e botão **Testar conexão**.
- Campos com texto de exemplo e **contorno vermelho em tempo real** quando o valor é inválido.
- Mensagens claras para regras violadas e para falhas de banco, sem expor SQL ao usuário.
- Aviso antes de fechar se houver itens digitados e ainda não salvos.
- Janela maximizada, pensada para uso em projetor.

---

## 📐 Regras de negócio

| Regra | Onde é garantida |
|---|---|
| Item que **já estava vencido quando a doação chegou** é recusado | `Doacao.validarItem()` → `DoacaoInvalidaException` |
| Quantidade entre 1 e 10.000; descrição e doador obrigatórios | Construtores e setters de `Item` e `Doacao` |
| Data de recebimento não pode ser futura | Construtor de `Doacao` |
| Perecível e não perecível exigem validade; higiene não vence | Construtores das subclasses |
| Não se distribui mais do que há em estoque, nem item vencido | `Item.retirar()` |
| O mesmo produto não se repete na mesma doação | Índice único no banco — dispara o **rollback** da transação |

### Prioridade de cada tipo (0 a 100)

| Tipo | Cálculo |
|---|---|
| 🔴 Perecível | `100 − 5 × dias para vencer` (mínimo 10); **+10** se refrigerado |
| 🟠 Não perecível | `70 − 1 por semana para vencer` (mínimo 5) |
| 🔵 Higiene | `5` fixo (não vence) |
| ⚫ Vencido | `0` — vai para o fim da fila para ser descartado |

---

## 🏛️ Arquitetura

O código é organizado em camadas. A tela nunca contém SQL: ela chama o modelo (que valida as
regras) e os DAOs (únicos responsáveis pelo acesso ao banco).

```
src/main/java
├── app/        Principal ............................ ponto de entrada
├── model/      Priorizavel (interface)
│               Item (abstrata) ← Perecivel, NaoPerecivel, Higiene
│               Doacao (composição: possui List<Item>)
│               FilaDistribuicao (laço polimórfico), LinhaEstoque, RankingDoador
├── dao/        Dao<T> (interface), DoacaoDAO, ItemDAO, Conexao ... único lugar com SQL
├── view/       TelaPrincipal, MenuLateral, PainelInicio, PainelDoacoes,
│               PainelEstoque, PainelFila, FormularioItem, Mensagens,
│               Tema, Icone, Celulas, Recarregavel (interface)
└── exception/  DoacaoInvalidaException (regra de negócio), PersistenciaException (banco)
```

<details>
<summary><b>Diagrama de classes — domínio</b></summary>
<br>
<img src="docs/diagrama-classes-dominio.png" alt="Diagrama de classes do domínio">
</details>

<details>
<summary><b>Diagrama de classes — camadas (view, dao)</b></summary>
<br>
<img src="docs/diagrama-classes-camadas.png" alt="Diagrama de classes das camadas">
</details>

---

## 🗄️ Banco de dados

Duas tabelas relacionadas por chave estrangeira (uma doação tem zero ou mais itens):

<img src="docs/modelo-banco.png" alt="Modelo do banco de dados" width="820">

- `doacao (id, doador, data_recebimento)`
- `item (id, doacao_id → doacao.id, tipo, descricao, quantidade, validade, refrigerado)`
- `ON DELETE CASCADE`: excluir a doação exclui seus itens.
- Restrições `CHECK` para o tipo e a quantidade, e índice único `(doacao_id, LOWER(descricao))`.

O script [`banco.sql`](banco.sql) cria a estrutura e insere dados de exemplo com datas relativas
ao dia atual, para que a fila sempre tenha itens urgentes na demonstração.

---

## 🧩 Orientação a objetos no código

| Conceito | Onde está |
|---|---|
| **Encapsulamento** | `Item`: atributos `private`; `setDescricao` e `setQuantidade` validam a entrada; `validade` é `final` e não tem setter. Em `Doacao`, `dataRecebimento` também não tem setter. |
| **Construtores que validam** | `Item`, `Perecivel` (`exigirValidade`), `Doacao` — um objeto inválido nunca chega a existir. |
| **Herança** | `Perecivel`, `NaoPerecivel` e `Higiene` estendem `Item` usando `super(...)`. |
| **Polimorfismo** | `calcularPrioridade()` sobrescrito (`@Override`) nas 3 subclasses; laço em `FilaDistribuicao.calcularResumo()` sobre `List<Item>`. |
| **Classe abstrata** | `Item`, com o método abstrato `getTipo()`. |
| **Interfaces** | `Priorizavel` (domínio), `Dao<T>` (persistência), `Recarregavel` (telas); `Icone` implementa `Icon` e `Celulas` implementa `TableCellRenderer`. |
| **Composição** | `Doacao` possui uma `List<Item>`; no banco, `ON DELETE CASCADE`. |
| **Exceção personalizada** | `DoacaoInvalidaException`, lançada no modelo e exibida na tela por `Mensagens.regra()`. |
| **Persistência** | SQL apenas em `dao/`, sempre com `PreparedStatement`. |
| **Transação** | `DoacaoDAO.salvar()`: `setAutoCommit(false)`, `commit()` e `rollback()`. |

---

## 🚀 Como executar

### Pré-requisitos

- **JDK 17** ou superior
- **Maven 3.9** ou superior (baixa automaticamente o driver do PostgreSQL e o FlatLaf)
- Um banco **PostgreSQL** (recomendado: projeto gratuito no [Neon](https://neon.tech))

### Passo a passo

**1. Clonar o repositório**

```bash
git clone https://github.com/SpellmanKing/Projeto_POO.git
cd Projeto_POO
```

**2. Criar o banco** — no Neon, abra o *SQL Editor* e execute o conteúdo de [`banco.sql`](banco.sql).

**3. Configurar a conexão** — copie `config.exemplo.properties` para `config.properties` e preencha:

```properties
db.url=jdbc:postgresql://HOST/neondb?sslmode=require
db.usuario=SEU_USUARIO
db.senha=SUA_SENHA
```

> O Neon exibe a conexão no formato `postgresql://USUARIO:SENHA@HOST/neondb?sslmode=require`.
> Para o JDBC, acrescente `jdbc:` ao início e separe usuário e senha nas outras chaves.
> O arquivo `config.properties` está no `.gitignore` e **nunca vai para o repositório**.

**4. Executar**

```bash
mvn compile exec:java
```

> Se o banco do Neon estiver em repouso, a primeira conexão pode levar alguns segundos.

### Plano B (sem internet)

Execute o mesmo `banco.sql` em um PostgreSQL local e altere apenas a URL:

```properties
db.url=jdbc:postgresql://localhost:5432/banco_alimentos
```

---

## 🎬 Roteiro de demonstração

1. **Inserir** — em *Doações*, informe o doador, adicione *Iogurte* (perecível, vence amanhã,
   refrigerado) e *Arroz 5kg* e salve. Na *Fila*, o iogurte aparece no topo com prioridade máxima.
2. **Regra violada** — adicione um item com validade de ontem: a `DoacaoInvalidaException`
   explica o motivo. Digite letras na quantidade: o campo fica com contorno vermelho.
3. **Rollback** — salve uma doação com *Arroz* e *arroz*: o banco recusa o produto repetido e
   **a doação inteira é desfeita**.
4. **Distribuir** — na *Fila*, tente entregar mais unidades do que existem (a regra recusa) e
   depois uma quantidade válida. Em seguida, use **Descartar vencidos**.
5. **Alterar e excluir** — altere o doador e a quantidade de um item; exclua uma doação e veja
   seus itens sumirem do estoque.
6. **Persistência** — feche e abra o sistema: os dados continuam no banco.

---

## 👤 Autor

<table>
  <tr>
    <td>
      <b>Calebe Ferreira</b><br>
      Projeto Integrador N2 — Programação Orientada a Objetos<br>
      <a href="https://github.com/SpellmanKing">github.com/SpellmanKing</a>
    </td>
  </tr>
</table>

O uso de ferramentas de apoio durante o desenvolvimento está declarado no artigo do projeto,
conforme as regras da disciplina.
