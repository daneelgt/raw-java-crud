# CRUD de Produtos em Java (sem framework)

Projeto de estudo: um sistema para **cadastrar, listar, buscar, atualizar e remover produtos**, feito só com Java puro.
Não usa Spring, Hibernate nem nenhum framework. As únicas coisas externas são os **drivers** do SQLite e do MySQL, que são bibliotecas (os "tradutores" entre o Java e o banco).

O projeto foi construído em 7 etapas, e cada uma está explicada abaixo:

1. **Console + memória**: um menu no terminal, com os dados guardados numa lista.
2. **Banco de dados**: os dados passam a ser salvos num arquivo SQLite, usando JDBC.
3. **API web**: o menu é trocado por um servidor que recebe pedidos pela internet.
4. **Testes automatizados**: um programa que testa o programa, sem JUnit.
5. **Concorrência**: o servidor passa a atender vários pedidos ao mesmo tempo.
6. **Robustez**: o servidor se protege de pedidos absurdos ou mal-intencionados.
7. **MySQL**: o projeto passa a funcionar com SQLite ou MySQL, escolhido por um arquivo de configuração.

---

## Sumário

- [O que é um CRUD](#o-que-é-um-crud)
- [Estrutura do projeto](#estrutura-do-projeto)
- [Como rodar](#como-rodar)
- [Etapa 1: camadas, modelo e validação](#etapa-1-camadas-modelo-e-validação)
- [Etapa 2: banco de dados com JDBC](#etapa-2-banco-de-dados-com-jdbc)
- [Etapa 3: a API, explicada do zero](#etapa-3-a-api-explicada-do-zero)
- [Etapa 4: testes automatizados](#etapa-4-testes-automatizados)
- [Etapa 5: vários pedidos ao mesmo tempo (threads)](#etapa-5-vários-pedidos-ao-mesmo-tempo-threads)
- [Etapa 6: robustez](#etapa-6-robustez)
- [Etapa 7: migrando para o MySQL](#etapa-7-migrando-para-o-mysql)
- [Erros que eu encontrei e o que aprendi com eles](#erros-que-eu-encontrei-e-o-que-aprendi-com-eles)
- [Glossário](#glossário)
- [Próximos passos](#próximos-passos)

---

## O que é um CRUD

CRUD são as 4 operações básicas que quase todo sistema faz com dados:

| Letra | Inglês | Português | No projeto |
|---|---|---|---|
| **C** | Create | Criar | Cadastrar um produto |
| **R** | Read | Ler | Listar, buscar por ID, buscar por nome |
| **U** | Update | Atualizar | Mudar nome, preço ou quantidade |
| **D** | Delete | Apagar | Remover um produto |

Um cadastro de clientes, uma lista de tarefas, um estoque: tudo isso é CRUD por baixo.

---

## Estrutura do projeto

```
raw-java-crud/
├── .vscode/
│   └── settings.json                 ← diz ao VS Code onde estão src, test e lib
├── lib/
│   ├── sqlite-jdbc-3.47.1.0.jar     ← driver do SQLite (obrigatório)
│   └── mysql-connector-j-9.6.0.jar  ← driver do MySQL (só para usar o MySQL)
├── produtos.db                       ← o banco SQLite (criado sozinho)
├── banco.properties.exemplo          ← modelo de configuração do MySQL (vai para o Git)
├── banco.properties                  ← a configuração de verdade, com senha (NÃO vai para o Git)
├── banco-teste.properties.exemplo    ← modelo do banco de testes no MySQL
├── mysql-setup.sql                   ← cria os bancos e o usuário no MySQL
├── test/br/com/crud/teste/           ← os testes (etapas 4 e 5)
│   ├── Verifica.java                 ← o "mini JUnit": confere os resultados
│   ├── ProdutoTeste.java             ← testa as regras do Produto
│   ├── ProdutoDAOTeste.java          ← testa os dois DAOs com os mesmos testes
│   ├── ConcorrenciaTeste.java        ← testa os DAOs com várias threads
│   └── RodarTestes.java              ← roda tudo e mostra o resumo
└── src/br/com/crud/
    ├── model/
    │   └── Produto.java              ← O QUE é um produto + suas regras
    ├── dao/
    │   ├── ProdutoDAO.java           ← o "contrato": quais operações existem
    │   ├── ProdutoDAOMemoria.java    ← versão que guarda numa lista (etapa 1)
    │   ├── ProdutoDAOJdbc.java       ← versão que guarda no banco (SQLite ou MySQL)
    │   └── ConnectionFactory.java    ← qual banco usar (lê o banco.properties)
    ├── app/
    │   └── Main.java                 ← menu do console (etapas 1 e 2)
    └── web/
        ├── Servidor.java             ← liga o servidor web com a thread pool
        ├── ProdutoHandler.java       ← recebe os pedidos e decide o que fazer
        ├── CorpoGrandeDemaisException.java ← erro para corpo acima do limite (413)
        └── Json.java                 ← converte Produto ↔ JSON
```

**A ideia principal:** cada pasta tem uma responsabilidade só. Por isso deu para trocar a lista pelo banco (etapa 2), o console pela web (etapa 3) e o SQLite pelo MySQL (etapa 7) sem reescrever o resto.

---

## Como rodar

### Pré-requisitos

- **Java 17 ou mais novo.**
- O arquivo **`sqlite-jdbc-3.47.1.0.jar`** dentro da pasta `lib`.
  Download direto: https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.47.1.0/sqlite-jdbc-3.47.1.0.jar
- **Não precisa instalar o SQLite.** O driver já traz o SQLite dentro dele.
- **MySQL é opcional.** Sem o arquivo `banco.properties`, o projeto usa o SQLite. Para usar o MySQL, veja a [etapa 7](#etapa-7-migrando-para-o-mysql).

### Pelo VS Code

Abra a pasta `crud-java` e rode:
- **`Main.java`** para o menu do console,
- **`Servidor.java`** para a API web, ou
- **`RodarTestes.java`** para rodar os testes.

Se aparecer o erro `No suitable driver found`, o VS Code não está vendo o `.jar`. Para resolver:

1. Crie o arquivo `.vscode/settings.json` com:
   ```json
   {
       "java.project.sourcePaths": ["src", "test"],
       "java.project.referencedLibraries": ["lib/**/*.jar"]
   }
   ```
2. Rode `Ctrl+Shift+P` → **"Java: Clean Java Language Server Workspace"**.

> O `sourcePaths` aponta para a pasta onde os **pacotes começam** (`test`), e não para a pasta dos arquivos (`test/br/com/crud/teste`).
> Se aparecer `Unresolved compilation problem`, o código nem compilou: veja os erros na aba **PROBLEMS** (`Ctrl+Shift+M`).
> Não use `"java.debug.settings.onBuildFailureProceed": true`. Essa opção deixa o VS Code rodar código que não compila e esconde os erros.

### Pelo terminal (Git Bash)

```bash
# Compilar (src + test)
javac -d out -cp "lib/*" $(find src test -name "*.java")

# Rodar o console
java -cp "out;lib/*" br.com.crud.app.Main

# Rodar o servidor
java -cp "out;lib/*" br.com.crud.web.Servidor

# Rodar os testes
java -cp "out;lib/*" br.com.crud.teste.RodarTestes
```

> No Windows o separador do classpath é `;`. No Linux e no Mac é `:`. As aspas são obrigatórias.

### Ver o banco

- **SQLite:** abra o `produtos.db` no **DBeaver** (Nova Conexão → SQLite → selecionar o arquivo).
  Se o Java der `database is locked`, salve ou descarte as alterações pendentes no DBeaver.
- **MySQL:** Nova Conexão → MySQL → host `localhost`, porta `3306`, usuário e senha do `banco.properties`.

---

## Etapa 1: camadas, modelo e validação

### As camadas

```
Main (tela)  →  ProdutoDAO (contrato)  →  ProdutoDAOMemoria (lista)
                                       →  ProdutoDAOJdbc (banco)
```

- **Model (`Produto`)**: os dados (`id`, `nome`, `preco`, `quantidadeItens`) e as regras que eles precisam respeitar. Não sabe nada de tela nem de banco.
- **DAO (Data Access Object)**: quem sabe **guardar e buscar** produtos.
- **Tela (`Main` ou `ProdutoHandler`)**: conversa com quem está usando.

### A interface `ProdutoDAO`: o truque mais importante

A interface é um **contrato**: diz *quais* operações existem, mas não *como* elas são feitas.

```java
public interface ProdutoDAO {
    Produto salvar(Produto p);
    List<Produto> listarTodos();
    int totalItens();
    Optional<Produto> buscarPorId(int id);
    List<Produto> buscarPorNome(String nome);
    boolean atualizar(Produto p);
    boolean remover(int id);
}
```

O `Main` só conhece a interface:

```java
private static final ProdutoDAO dao = new ProdutoDAOJdbc(); // antes: new ProdutoDAOMemoria();
```

Trocar a lista pelo banco custou **uma linha**. O resto do programa nem percebeu.

> Quando eu adiciono um método na interface, **todas** as classes que a implementam são obrigadas a implementá-lo. Foi por isso que o `ProdutoDAOMemoria` "reclamou" quando eu criei o `buscarPorNome`.

### `ProdutoDAOMemoria` = um "banco de mentira"

O `ArrayList` faz o papel do banco, e o `ProdutoDAOMemoria` é quem sabe falar com ele. A correspondência com o SQL é direta:

| Memória | Banco |
|---|---|
| `produtos.add(p)` | `INSERT INTO produto ...` |
| `produtos.stream().filter(...)` | `SELECT ... WHERE id = ?` |
| `produtos.removeIf(...)` | `DELETE FROM produto WHERE id = ?` |
| `proximoId++` | `AUTOINCREMENT` |

A diferença: os dados da lista **somem** quando o programa fecha.

### `Optional` x `List`

- **`Optional<Produto>`**: guarda **no máximo um** valor. Bom para `buscarPorId`, porque o ID é único.
- **`List<Produto>`**: guarda **vários**. Necessário no `buscarPorNome`, porque vários produtos podem ter "Ca" no nome.

### Validação: a regra mora no `Produto`

```java
public Produto(String nome, double preco, int quantidade) {
    setNome(nome);               // o construtor USA os setters...
    setPreco(preco);
    setQuantidadeItens(quantidade);
}

public void setNome(String nome) {
    if (nome == null || nome.isBlank())          // ...e os setters validam
        throw new IllegalArgumentException("Nome não pode ser vazio.");
    String limpo = nome.trim();
    if (limpo.length() > 100)
        throw new IllegalArgumentException("Nome não pode ter mais de 100 caracteres.");
    this.nome = limpo;                           // guarda SÓ depois de passar em tudo
}
```

Assim é **impossível** existir um `Produto` inválido em qualquer parte do sistema: no console, na API ou vindo do banco.

> **Regra de bolso para setters:** valida tudo primeiro, altera por último. Se o campo for alterado antes da conferência, a exceção é lançada, mas o valor inválido já ficou guardado.

### Exceções

- `throw new IllegalArgumentException("mensagem")` **lança** um erro.
- `try { ... } catch (IllegalArgumentException e) { ... }` **captura** o erro e permite continuar.
- `e.getMessage()` devolve o texto que foi escrito no `throw`.
- Se ninguém capturar, a exceção sobe até o topo e **o programa morre**.

Existem dois tipos:
- **Checked** (ex.: `SQLException`): o compilador **obriga** a tratar.
- **Unchecked** (ex.: `IllegalArgumentException`, `RuntimeException`): não obriga.

> `try/catch` só faz sentido em volta de código que **pode lançar** exceção. Um `if (preco < 0)` nunca lança nada, então um `try` em volta dele não serve para nada.

### Como ler um stack trace

```
Exception in thread "main" java.lang.IllegalArgumentException: Preço não pode ser negativo.
    at br.com.crud.model.Produto.setPreco(Produto.java:39)     ← onde o erro NASCEU
    at br.com.crud.model.Produto.<init>(Produto.java:15)       ← quem chamou
    at br.com.crud.app.Main.atualizar(Main.java:69)            ← quem chamou esse
    at br.com.crud.app.Main.main(Main.java:29)                 ← o começo de tudo
```

- Leia **de baixo para cima** para ver o caminho percorrido.
- Se houver vários `Caused by:`, o **último** é a causa raiz.

### Ordem das leituras no console

O Java executa as linhas de cima para baixo, e os argumentos de um método da esquerda para a direita. Ler cada valor numa variável deixa a ordem óbvia:

```java
String nome = lerTexto("Nome: ");          // 1º
double preco = lerDouble("Preço: ");       // 2º
int quantidade = lerInt("Quantidade: ");   // 3º
```

---

## Etapa 2: banco de dados com JDBC

### O que é JDBC

**JDBC** é o jeito padrão do Java conversar com bancos de dados (tudo que está em `java.sql`).
Ele é só um contrato. Quem fala com cada banco específico é o **driver**:

```
Meu código  →  JDBC (java.sql)  →  Driver (.jar)  →  SQLite
              "o contrato"         "o tradutor"      "o banco"
```

Sem o `.jar` aparece o erro `No suitable driver found`.

### SQLite x MySQL

| | SQLite | MySQL |
|---|---|---|
| Instalação | Nenhuma, só o `.jar` | Precisa instalar e rodar um servidor |
| Onde fica o banco | Um arquivo (`produtos.db`) | Dentro do servidor |
| Usuário e senha | Não tem | Tem |
| Trocar no projeto | — | `banco.properties` + driver do MySQL + o `CREATE TABLE` do MySQL ([etapa 7](#etapa-7-migrando-para-o-mysql)) |

### As 4 peças do JDBC

| Peça | O que é | Analogia |
|---|---|---|
| `Connection` | Conexão aberta com o banco | Uma ligação telefônica |
| `PreparedStatement` | Um comando SQL pronto para executar | O que eu vou falar |
| `ResultSet` | O resultado de um `SELECT` | A resposta do outro lado |
| `SQLException` | Erro vindo do banco | A ligação caiu |

### O roteiro de todo método do DAO

```java
String sql = "UPDATE produto SET nome = ?, preco = ?, quantidade_itens = ? WHERE id = ?"; // 1. SQL com ?
try (Connection conn = ConnectionFactory.getConnection();                                 // 2. abre
     PreparedStatement ps = conn.prepareStatement(sql)) {
    ps.setString(1, p.getNome());                                                         // 3. preenche os ?
    ps.setDouble(2, p.getPreco());                                                        //    (começa em 1!)
    ps.setInt(3, p.getQuantidadeItens());
    ps.setInt(4, p.getId());
    return ps.executeUpdate() > 0;                                                        // 4. executa
} catch (SQLException e) {
    throw new RuntimeException("Erro ao atualizar produto", e);                           // 5. trata o erro
}                                                                                         // 6. fecha sozinho
```

- **`executeUpdate()`**: para `INSERT`, `UPDATE` e `DELETE`. Devolve **quantas linhas foram afetadas**.
- **`executeQuery()`**: para `SELECT`. Devolve um `ResultSet`.

### try-with-resources: `try (...)`

Tudo que é aberto **dentro dos parênteses** é fechado automaticamente no final, mesmo se der erro.
Conexão esquecida aberta é um bug clássico: uma hora o banco recusa novas conexões.

### Por que transformar `SQLException` em `RuntimeException`

Para o erro de banco não "vazar" para a interface `ProdutoDAO`. Senão o `ProdutoDAOMemoria`, que nem usa banco, teria que declarar `throws SQLException`, e o `Main` teria que tratar erro de SQL.
O `e` no final (`new RuntimeException("...", e)`) guarda o erro original dentro, para não perder a causa.

### Lendo do banco com `ResultSet`

```java
while (rs.next()) {              // avança linha por linha; false quando acabar
    lista.add(montarProduto(rs));
}
```

O `montarProduto` faz o **mapeamento**: transforma uma linha do banco (coluna `quantidade_itens`) em objeto Java (atributo `quantidadeItens`). Frameworks como o Hibernate fazem isso sozinhos, e aqui eu fiz na mão.

### SQL Injection: por que sempre usar `?`

```java
// NUNCA FAÇA ISSO:
String sql = "SELECT * FROM produto WHERE nome = '" + nome + "'";
```

Se alguém digitar `' OR '1'='1`, o SQL vira `... WHERE nome = '' OR '1'='1'` e devolve **tudo**. Com outros textos, dá até para apagar tabelas.
Com `PreparedStatement` e `?`, o valor é sempre tratado como **dado**, nunca como comando.

### SQL que eu usei

```sql
SELECT * FROM produto WHERE nome LIKE ?                     -- busca por trecho ("%" + trecho + "%")
SELECT COUNT(*) FROM produto                                -- QUANTOS produtos (linhas)
SELECT COALESCE(SUM(quantidade_itens), 0) FROM produto      -- SOMA das quantidades
```

- `%` no `LIKE` significa "qualquer coisa": `%Ca%` acha "Caneta" e "Caderno".
- `COUNT` conta **linhas**, `SUM` soma uma **coluna**. São perguntas diferentes!
- `COALESCE(x, 0)` = "se `x` for `NULL`, usa 0". Necessário porque o `SUM` de uma tabela vazia é `NULL`.

---

## Etapa 3: a API, explicada do zero

### Primeiro: o que é uma API?

Pense num **restaurante**:

| No restaurante | No projeto |
|---|---|
| 🧑 O **cliente** faz o pedido | Quem usa a API: o `curl`, um site, um app de celular |
| 📋 O **cardápio** diz o que dá para pedir | A lista de rotas (endereços) da API |
| 🤵 O **garçom** anota, leva para a cozinha e traz o prato | O `ProdutoHandler` |
| 👨‍🍳 A **cozinha** prepara | O `ProdutoDAOJdbc` |
| 🗄️ A **despensa** guarda os ingredientes | O banco `produtos.db` |

O cliente **nunca entra na cozinha**. Ele só conversa com o garçom, seguindo o cardápio.
Uma **API** é exatamente isso: um "garçom" que deixa outros programas usarem o seu sistema sem precisar saber como ele funciona por dentro.

No console, quem usava o sistema era uma **pessoa** digitando. Na API, quem usa normalmente é **outro programa**. É assim que um app de celular conversa com o servidor de uma loja, por exemplo.

### Como se faz um pedido: endereço + verbo

Todo pedido para a API tem duas partes principais.

**1. O endereço (URL): "do que" eu estou falando**

```
http://localhost:8080/produtos/3
└─┬─┘  └───┬───┘ └┬─┘ └──┬───┘└┬┘
  │        │      │      │     └─ qual produto (o ID 3)
  │        │      │      └─────── qual assunto (produtos)
  │        │      └────────────── a "porta" do servidor
  │        └───────────────────── qual computador (localhost = o meu próprio)
  └────────────────────────────── o protocolo (a "língua" da web)
```

**2. O verbo (método HTTP): "o que" eu quero fazer**

| Verbo | Significa | Equivale a |
|---|---|---|
| `GET` | "me mostra" | Ler |
| `POST` | "cria isso aqui" | Criar |
| `PUT` | "troca por isso aqui" | Atualizar |
| `DELETE` | "apaga" | Remover |

O **mesmo endereço** com **verbos diferentes** faz coisas diferentes:
- `GET /produtos/3` mostra o produto 3.
- `DELETE /produtos/3` apaga o produto 3.

### O cardápio desta API

| Pedido | O que faz | Equivale no menu |
|---|---|---|
| `GET /produtos` | Lista todos | 2 - Listar |
| `GET /produtos?nome=ca` | Busca por trecho do nome | 6 - Buscar por nome |
| `GET /produtos/3` | Mostra o produto 3 | 3 - Buscar por ID |
| `GET /produtos/total` | Soma de todos os itens em estoque | — |
| `POST /produtos` | Cria um produto | 1 - Cadastrar |
| `PUT /produtos/3` | Atualiza o produto 3 | 4 - Atualizar |
| `DELETE /produtos/3` | Remove o produto 3 | 5 - Remover |

### JSON: a "língua" dos dados

Quando o cliente manda um produto, ou o servidor devolve um, os dados vão num formato de texto chamado **JSON**:

```json
{"id": 1, "nome": "Caneta", "preco": 2.50, "quantidadeItens": 10}
```

- `{ }` é **um** objeto (um produto).
- `"chave": valor`: texto vai entre aspas, número não.
- `[ ]` é uma **lista**: `[{...}, {...}]`.

É como uma ficha de papel com campos preenchidos, só que num formato que qualquer linguagem de programação entende.

> O `Json.java` deste projeto foi feito à mão, para aprender. Ele só procura os campos com expressões regulares, sem conferir se o texto é JSON de verdade. Em projeto real, use uma biblioteca como a **Gson**.

### Códigos de status: a "resposta curta" do garçom

Toda resposta vem com um **número** que resume como foi:

| Código | Nome | O garçom diria... | Quando acontece aqui |
|---|---|---|---|
| **200** | OK | "Aqui está." | `GET`, `PUT` deram certo |
| **201** | Created | "Pedido anotado, aqui está o número dele." | `POST` criou o produto |
| **204** | No Content | "Feito. Não tenho nada para entregar." | `DELETE` deu certo |
| **400** | Bad Request | "Não entendi o seu pedido." | Nome vazio, preço negativo, JSON quebrado |
| **413** | Payload Too Large | "Isso é grande demais para eu carregar." | Corpo do pedido com mais de 4096 bytes |
| **404** | Not Found | "Isso não existe." | ID que não está no banco |
| **405** | Method Not Allowed | "Isso não se pede aqui." | `PATCH /produtos/1` |
| **500** | Internal Server Error | "Deu problema na cozinha." | Erro no banco ou bug no servidor |

**Regra de bolso:**
- **2xx** = deu certo.
- **4xx** = **o cliente** errou (ele pode corrigir e tentar de novo).
- **5xx** = **o servidor** errou (o cliente não tem o que fazer).

**Por que o `DELETE` devolve 204 e não "Removido!"?**
Depois de apagar, não sobra nenhum dado útil para devolver. O código 204 já diz "deu certo". Quem usa a API é um **programa**, e ele decide pelo **número**, não pelo texto. Quem escolhe a mensagem bonita para o usuário é a tela, não a API.

### Como o código funciona por dentro

**`Servidor.java`**: liga tudo.

```java
HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);  // cria na porta 8080
server.createContext("/produtos", new ProdutoHandler(dao));             // "/produtos" vai pro handler
server.start();                                                         // liga
```

O `HttpServer` já vem no Java, então não precisa de framework.

**`ProdutoHandler.java`**: o garçom. É o equivalente ao `switch (opcao)` do menu, mas decidindo por **verbo + endereço**:

```java
String[] partes = caminho.split("/");   // "/produtos/3" → ["", "produtos", "3"]

if (partes.length == 2) {                                       // /produtos
    // GET → listar, POST → criar
} else if (partes.length == 3 && partes[2].equals("total")) {  // /produtos/total
    // GET → totalItens
} else if (partes.length == 3) {                                // /produtos/{id}
    // GET → buscar, PUT → atualizar, DELETE → remover
}
```

> **A ordem importa!** O `/total` precisa vir **antes** do `/{id}`. Senão o código tenta transformar `"total"` em número e dá "ID inválido". Regra: **o caso mais específico vem antes do mais genérico.**

**Um `try/catch` só para tudo**: as exceções que o `Produto` já lança viram códigos HTTP:

```java
} catch (IllegalArgumentException e) {   // dado inválido → culpa do cliente
    responder(ex, 400, Json.erro(e.getMessage()));
} catch (RuntimeException e) {           // erro no banco → culpa do servidor
    responder(ex, 500, Json.erro("Erro interno no servidor."));
}
```

O erro pode nascer 3 métodos abaixo (`Produto.setNome` ← `Json.lerProduto` ← `criar`) e é capturado aqui, num lugar só.

### Como testar a API

**No navegador** (só funciona para `GET`):
- http://localhost:8080/produtos
- http://localhost:8080/produtos/1
- http://localhost:8080/produtos?nome=ca
- http://localhost:8080/produtos/total

**No Git Bash, com `curl`** (funciona para tudo):

```bash
# Criar
curl -X POST localhost:8080/produtos -d '{"nome":"Caneta","preco":2.5,"quantidadeItens":10}'

# Listar
curl localhost:8080/produtos

# Buscar por nome
curl "localhost:8080/produtos?nome=ca"

# Total de itens em estoque
curl localhost:8080/produtos/total

# Atualizar o produto 1
curl -X PUT localhost:8080/produtos/1 -d '{"nome":"Caneta Azul","preco":3.90,"quantidadeItens":12}'

# Remover o produto 1   (-i mostra o código de status)
curl -i -X DELETE localhost:8080/produtos/1

# Testar a validação (deve voltar 400)
curl -i -X POST localhost:8080/produtos -d '{"nome":"","preco":2,"quantidadeItens":1}'
```

O que significa cada pedaço do `curl`:
- `-X POST`: qual verbo usar (sem isso, é `GET`).
- `-d '...'`: os dados enviados (o JSON).
- `-i`: mostra também o código de status e os cabeçalhos da resposta.

O terminal do servidor mostra cada pedido que chega (`POST /produtos`, `GET /produtos/1`...).

---

## Etapa 4: testes automatizados

### O que é um teste automatizado

Até a etapa 3, eu testava **na mão**: rodava, digitava, olhava e conferia.
Um teste automatizado é **um programa que testa o meu programa**. Ele faz o que eu faria, confere os resultados e avisa se algo saiu diferente do esperado.

A vantagem: todos os testes rodam em 1 segundo, **toda vez** que eu mudo alguma coisa. Se eu quebrar algo sem querer, fico sabendo na hora.

### O "mini JUnit": `Verifica.java`

Três conferências simples. Se uma falhar, ela lança `AssertionError` e o teste é marcado com ✘.

```java
Verifica.igual(15, dao.totalItens(), "10 + 5");      // os dois valores são iguais?
Verifica.verdadeiro(a.getId() > 0, "id positivo");   // a condição é verdadeira?
Verifica.lancaExcecao(IllegalArgumentException.class,
    () -> new Produto("", 1, 1), "nome vazio");      // ESSE código dá erro?
```

> Às vezes o comportamento **certo** é dar erro: criar um produto com preço negativo **tem que** falhar. O `lancaExcecao` testa isso.

### Todo teste tem 3 partes

```java
r.teste("totalItens SOMA as quantidades (não conta produtos)", () -> {
    ProdutoDAO dao = fabrica.get();                  // 1. PREPARA: um DAO vazio
    dao.salvar(new Produto("Caneta", 1, 10));
    dao.salvar(new Produto("Caderno", 1, 5));

    int total = dao.totalItens();                    // 2. EXECUTA: o que está sendo testado

    Verifica.igual(15, total, "10 + 5");             // 3. CONFERE: deu o esperado?
});
```

### O mesmo teste nos dois DAOs

```java
ProdutoDAOTeste.registrar(r, "Memória", ProdutoDAOMemoria::new);
ProdutoDAOTeste.registrar(r, "JDBC",    () -> new ProdutoDAOJdbc());
```

Os **mesmos testes** rodam nas duas implementações. Isso testa o **contrato** (a interface `ProdutoDAO`): as duas versões têm que se comportar igual.
Foi assim que apareceu o bug das maiúsculas: o `LIKE` do banco ignorava, o `contains` da memória não.

O `fabrica.get()` cria um DAO **novo e vazio** para cada teste, assim um teste não interfere no outro.

### Um banco só para testes

Os testes não podem mexer no `produtos.db` de verdade. Por isso o `ConnectionFactory` ganhou o `usarBanco()`:

```java
ConnectionFactory.usarBanco("jdbc:sqlite:teste.db");
```

O `teste.db` é apagado antes de cada teste e no final.

> A URL deixou de ser `final`. `final` quer dizer "esse valor nunca muda", e agora os testes precisam mudá-la.

### Boas práticas que aprendi

- **Um teste precisa conferir algo que o meu código faz.** Comparar `0.1 + 0.2` com `0.3` testa o Java, não o `Produto`.
- **Um teste que falha sempre é pior que nenhum.** Eu me acostumo a ver ✘ e paro de prestar atenção.
- **A descrição diz o assunto** (`"preço"`). Os valores esperado e obtido o `Verifica` já mostra.
- **Sabotar de propósito** (trocar `>` por `>=`, apagar o `trim()`) prova que os testes pegam erros de verdade.
- **Cada teste protege uma coisa.** Sem o `trim()`, falha o teste dos espaços nas pontas. O do nome só com espaços continua passando, porque quem pega aquele caso é o `isBlank()`.

### Curiosidade: dinheiro e `double`

```java
0.1 + 0.2   // dá 0.30000000000000004, e não 0.3
```

O `double` guarda números em binário e não representa todos os decimais de forma exata. Para estudo, tudo bem. Em sistema de verdade, dinheiro se guarda em **`BigDecimal`** ou em **centavos** num `int`/`long` (R$ 2,99 vira `299`).

---

## Etapa 5: vários pedidos ao mesmo tempo (threads)

### O que é uma thread

Numa **lanchonete**:
- **Uma thread** é **um atendente**.
- **Os pedidos** são os clientes na fila.

Até a etapa 4, o servidor tinha **um atendente só**. Medi isso com um atraso de 2 segundos na listagem e 5 pedidos ao mesmo tempo:

```
ANTES (1 atendente):            DEPOIS (10 atendentes):
  pedido 1: 2s                    todos os 5 pedidos: 2s
  pedido 2: 4s                    total: 2 segundos
  pedido 3: 6s
  pedido 4: 8s                    [pool-1-thread-1] GET /produtos
  pedido 5: 10s                   [pool-1-thread-5] GET /produtos
  total: 10 segundos              [pool-1-thread-4] GET /produtos
```

Uma **thread pool** é uma **equipe fixa de atendentes**. Quem termina um pedido já pega o próximo da fila. Isso é mais barato que contratar e demitir um atendente por cliente (criar e destruir uma thread por pedido).

### A mudança no código

```java
HttpServer server = HttpServer.create(new InetSocketAddress(porta), 0);
server.createContext("/produtos", new ProdutoHandler(dao));

ExecutorService equipe = Executors.newFixedThreadPool(10);
server.setExecutor(equipe);

server.start();   // ← SEMPRE por último
```

> **A ordem importa!** O `setExecutor` precisa vir **antes** do `start()`. Depois, o servidor lança `IllegalStateException: server already started` e continua com um atendente só. É como contratar a equipe **antes** de abrir as portas.

O log do `ProdutoHandler` mostra qual thread atendeu cada pedido: `[pool-1-thread-3] GET /produtos`.

**Por que 10 threads e não 10 mil?** Cada thread gasta memória e tempo do processador, e o SQLite só deixa uma escrita por vez: mais threads só aumentariam a fila no banco.

### Como testar o "antes e depois"

1. Coloque temporariamente no **começo** do `listar` do `ProdutoHandler`:
   ```java
   try { Thread.sleep(2000); } catch (InterruptedException e) {}
   ```
   (No começo, e não depois do `responder`! Senão o atendente entrega o pedido na hora e só depois "tira a pausa".)
2. Rode o `Servidor` e dispare 5 pedidos juntos no Git Bash:
   ```bash
   for i in 1 2 3 4 5; do curl -s -o /dev/null -w "pedido $i: %{time_total}s\n" localhost:8080/produtos & done; wait
   ```
3. **Tire o `sleep` depois!**

### Condição de corrida (race condition)

Com vários atendentes, **duas threads podem mexer na mesma coisa ao mesmo tempo**.
O `ConcorrenciaTeste` coloca 10 threads salvando 50 produtos cada, todas juntas. O esperado são 500. A versão em memória deu 498, 496, 499... **cada vez um número diferente**.

O motivo: o `proximoId++` parece uma operação só, mas são três passos:

```
Thread A: LER  → 7
Thread B: LER  → 7          ← leu antes de A gravar!
Thread A: GRAVA 8, produto ganha id 7
Thread B: GRAVA 8, produto ganha id 7   ← id repetido!
```

O `ArrayList` também não foi feito para duas threads adicionando ao mesmo tempo: às vezes uma sobrescreve a outra e um produto some.

**Por que é traiçoeiro:** às vezes o bug aparece, às vezes não. Numa rodada a memória passou por sorte. Por isso o teste usa um `CountDownLatch` como "portão de largada": todas as threads esperam e saem **juntas**, para aumentar a chance de colisão.

### A correção: `synchronized`

```java
@Override
public synchronized Produto salvar(Produto p) {
    p.setId(proximoId++);
    produtos.add(p);
    return p;
}
```

Um método `synchronized` funciona como um **banheiro com chave**: enquanto uma thread está dentro, as outras esperam na porta.

> **Todos** os métodos que leem ou mexem na lista precisam de `synchronized`, inclusive os que só leem, como o `listarTodos` e o `buscarPorNome`. Se uma thread percorre a lista enquanto outra faz `add`, dá problema do mesmo jeito.

### O banco ocupado: `SQLITE_BUSY`

No meu PC (Windows), o JDBC também falhou no teste de concorrência:

```
thread 1 deu erro: java.lang.RuntimeException: Erro ao salvar produto
```

Essa mensagem é só o "embrulho" do DAO. O erro verdadeiro está na **causa**, que aparece com `e.getCause()`:

```
org.sqlite.SQLiteException: [SQLITE_BUSY] The database file is locked (database is locked)
```

O SQLite deixa **uma escrita por vez** e coloca as outras numa fila. Mas cada uma espera no máximo **3 segundos** (o padrão). No Windows, gravar em disco é mais lento, a fila demorou mais que isso e as threads desistiram.

A correção é aumentar a espera, direto na URL:

```java
public static Connection getConnection() throws SQLException {
    return DriverManager.getConnection(url + "?busy_timeout=10000");  // espera até 10s
}
```

Coloquei no `getConnection()` para valer tanto no `produtos.db` quanto no `teste.db`.

> **Lição principal:** no Linux esse teste passava, no Windows não. **Concorrência depende da máquina e do momento.** Um teste que passa uma vez não prova nada: rode várias vezes, e em mais de um computador.

### Lendo a saída dos testes de concorrência

O `RodarTestes` só imprime o nome do teste **depois** que ele termina, mas as mensagens "thread X deu erro" aparecem **durante** o teste. Então os erros que aparecem logo **abaixo** de um teste pertencem ao teste **seguinte**:

```
  ✔ [Memória] 10 threads ... não perdem nada     ← memória terminou: passou
        thread 1 deu erro: ...                    ← erros DURANTE o teste do JDBC
  ✘ [JDBC] 10 threads ... não perdem nada        ← JDBC terminou: falhou
```

(No terminal do Windows, o ✔ e o ✘ podem aparecer como `?`.)

---

## Etapa 6: robustez

### O que é robustez

Até a etapa 5, eu me protegia do cliente que **erra sem querer** (nome vazio, preço negativo).
Robustez é se proteger do cliente que manda algo **absurdo**, por descuido ou de propósito, para derrubar o servidor.

> **Regra de robustez:** nunca confie no que o cliente diz. Confira você mesmo.

### Problema 1: um pedido gigante derrubava o servidor

O `lerCorpo` usava `readAllBytes()`, que lê **tudo** que o cliente mandar para a memória. Um pedido de 50 MB num servidor com 64 MB de memória deu:

```
java.lang.OutOfMemoryError: Java heap space
    at java.io.InputStream.readAllBytes(...)
    at br.com.crud.web.ProdutoHandler.lerCorpo(...)
```

E o cliente ficou **esperando para sempre**, sem resposta.

**A correção:** ler no **máximo** 4096 bytes.

```java
private static final int LIMITE_CORPO = 4096;

private String lerCorpo(HttpExchange ex) throws IOException {
    byte[] bytes = ex.getRequestBody().readNBytes(LIMITE_CORPO + 1);
    if (bytes.length > LIMITE_CORPO) {
        throw new CorpoGrandeDemaisException(LIMITE_CORPO);
    }
    return new String(bytes, StandardCharsets.UTF_8);
}
```

O truque é o **`+ 1`**: eu peço 4097 bytes. Se vierem 4097, passou do limite, não importa se o corpo tinha 5 KB ou 50 GB. O servidor nunca carrega mais que 4 KB por pedido.
(O 4096 é o mesmo `MAX_BODY_LEN` do raw-clang-crud. Um produto em JSON tem uns 100 bytes.)

A exceção é **própria** porque precisa virar outro código HTTP: **413 Payload Too Large**, e não 400.

```java
} catch (CorpoGrandeDemaisException e) {
    responder(ex, 413, Json.erro(e.getMessage()));
} catch (IllegalArgumentException e) {
    responder(ex, 400, Json.erro(e.getMessage()));
}
```

> **Por que não confiar no cabeçalho `Content-Length`?** O cliente diz lá o tamanho do corpo, mas ele pode mentir, ou nem mandar. O `readNBytes` confere de verdade.

### Problema 2: a regex do `Json` estourava com nomes longos

Um pedido **dentro** do limite, com um nome de 4 mil letras, também ficou sem resposta:

```
java.lang.StackOverflowError
    at java.util.regex.Pattern$Loop.match(...)
```

A expressão regular que lia textos funcionava até umas mil letras e estourava a partir de 2 mil.

**O que é `StackOverflowError`:** cada vez que um método chama outro, o Java guarda um "lembrete" numa pilha, para saber para onde voltar. A regex antiga fazia o motor de regex se chamar de novo **para cada letra**. Com 2 mil letras, a pilha enchia.

**A correção** foi reescrever a regex num formato que pega o texto comum de uma vez só:

```
antes:  ((?:[^"\\]|\\.)*)
depois: ([^"\\]*(?:\\.[^"\\]*)*)
```

As duas aceitam os mesmos textos (inclusive `\"` escapado). A nova aguenta 100 mil letras.

> Esse bug estava no código desde a etapa 3. Ninguém percebeu porque ninguém tinha mandado um nome comprido. **Testar casos extremos vale a pena.**

### Problema 3: alguns erros escapavam de todos os `catch`

O Java tem duas famílias de problemas:

```
Throwable
├── Exception              ← erros que o programa pode tratar
│   └── RuntimeException
│       └── IllegalArgumentException ...
└── Error                  ← problemas graves da máquina virtual
    ├── OutOfMemoryError
    └── StackOverflowError
```

`OutOfMemoryError` e `StackOverflowError` são **`Error`**, não `Exception`. Nenhum `catch (RuntimeException e)` pega eles: a thread morria e o cliente ficava pendurado.

**A rede de segurança**, no fim do `handle`:

```java
} catch (Error e) {
    e.printStackTrace();
    try {
        responder(ex, 500, Json.erro("Erro interno no servidor."));
    } catch (Throwable ignorado) {
        ex.close();   // se nem responder der, pelo menos fecha a conexão
    }
}
```

Não dá para "consertar" um `Error` aqui. Mas pelo menos o cliente recebe um 500 em vez de esperar para sempre.

### Limite de tamanho do nome

Um produto com 4 mil letras no nome era aceito. Agora o `setNome` recusa nomes com **mais de 100 caracteres** (depois do `trim()`).

### Onde fica cada limite

| Limite | Onde | Por quê |
|---|---|---|
| Nome com no máximo 100 caracteres | `Produto` | **Regra do negócio**: vale em qualquer lugar (console, API, testes, banco) |
| Corpo com no máximo 4096 bytes | `ProdutoHandler` | **Proteção técnica da web**: o risco só existe quando os dados chegam pela rede |

- O **handler** é o **porteiro do prédio**: barra pacotes grandes demais na entrada.
- O **`Produto`** é o **dono do apartamento**: decide o que pode ficar dentro de casa.

Um não substitui o outro: um nome de 4 mil letras cabe nos 4096 bytes (passa pelo porteiro), mas é recusado pelo `Produto`.

### Testes de fronteira

Para testar um limite, confira **exatamente na fronteira**, dos dois lados:

```java
r.teste("Nome com exatamente 100 caracteres é aceito", () -> {
    Produto p = new Produto("A".repeat(100), 1, 1);
    Verifica.igual(100, p.getNome().length(), "tamanho do nome");
});

r.teste("Nome com 101 caracteres é recusado", () ->
    Verifica.lancaExcecao(IllegalArgumentException.class,
        () -> new Produto("A".repeat(101), 1, 1), "101 caracteres"));
```

- Testar só 123 e 124 não pegaria um `>=` no lugar de `>` (que recusaria 100).
- `"A".repeat(100)` deixa o tamanho **óbvio** só de ler. Com um texto "Lorem ipsum", é preciso contar.

### Como testar no Git Bash

```bash
# Gera um arquivo de 10 mil letras e manda (deve voltar 413)
head -c 10000 /dev/zero | tr '\0' 'A' > grande.txt
curl -i -X POST localhost:8080/produtos --data-binary @grande.txt
```

---

## Etapa 7: migrando para o MySQL

### A promessa da etapa 2 era só meio verdade

Na etapa 2, a ideia era: "para trocar de banco, é só mudar a URL". Trocando **só** a URL, deu:

```
java.sql.SQLSyntaxErrorException: You have an error in your SQL syntax...
```

Cada banco tem o seu **"sotaque" de SQL** (o nome técnico é **dialeto**). O básico (`SELECT`, `INSERT`, `UPDATE`, `DELETE`, `WHERE`, `LIKE`) é igual em todos, mas alguns detalhes mudam.

A separação em camadas ajudou muito: **todas** as diferenças ficaram em 2 arquivos (`ConnectionFactory` e `ProdutoDAOJdbc`). O `Produto`, o `Main`, a API e a interface `ProdutoDAO` não mudaram nada.

### As 4 diferenças entre os bancos

**1. O `CREATE TABLE`.** O DAO tem uma versão para cada banco e escolhe pelo `ConnectionFactory.ehSqlite()`:

| | SQLite | MySQL |
|---|---|---|
| id automático | `INTEGER PRIMARY KEY AUTOINCREMENT` | `INT AUTO_INCREMENT PRIMARY KEY` |
| nome | `TEXT` | `VARCHAR(100)` |
| preço | `REAL` | `DECIMAL(10,2)` |

- `VARCHAR(100)` é o limite de 100 caracteres do `Produto`, agora garantido **também pelo banco**.
- `DECIMAL(10,2)` guarda os centavos **exatos**, sem o problema do `0.1 + 0.2` do `double`.
- `CHARACTER SET utf8mb4` garante que acentos e emojis sejam guardados direito.

**2. Como pegar o id gerado.** O `SELECT last_insert_rowid()` só existe no SQLite. Agora uso o jeito **padrão do JDBC**, que funciona em qualquer banco:

```java
PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);  // "me devolve o id gerado"
ps.executeUpdate();
ResultSet rs = ps.getGeneratedKeys();
if (rs.next()) p.setId(rs.getInt(1));
```

**3. O `busy_timeout`.** É uma opção só do SQLite, então só é usada quando o banco é SQLite.

**4. Usuário e senha.** O SQLite é só um arquivo, mas o MySQL pede login.

### Onde fica a senha: `banco.properties`

> **Regra:** senha nunca vai no código. O repositório é **público**, e tudo que está no código vai parar no GitHub.

O `ConnectionFactory` procura um arquivo **exatamente** com o nome `banco.properties` na pasta do projeto:

```properties
url=jdbc:mysql://localhost:3306/loja
usuario=crud
senha=sua-senha
```

- **Se existir:** usa o banco configurado ali.
- **Se não existir:** usa o SQLite (`produtos.db`).

Ele está no `.gitignore`, então **nunca vai para o Git**. No VS Code, aparece **acinzentado**: é o sinal de que o Git está ignorando o arquivo.

No repositório vai só o **`banco.properties.exemplo`**, um **modelo** com uma senha falsa. Quem baixar o projeto **copia** o modelo, tira o `.exemplo` do nome e coloca a própria senha.

> **Cuidado:** não coloque a senha no `.exemplo`. Ele **vai** para o Git, e o `ConnectionFactory` nem lê esse arquivo.

O `Servidor` mostra qual banco está em uso quando liga, sem mostrar a senha:

```
Servidor rodando em http://localhost:8080/produtos
Banco: jdbc:mysql://localhost:3306/loja (usuário: crud)
```

### Testes nos dois bancos

Se existir o `banco-teste.properties`, o `RodarTestes` roda os testes do DAO e de concorrência **também no MySQL**:

```
ProdutoDAO - versão com SQLite       → 13 testes ✔
ProdutoDAO - versão com MySQL        → 13 testes ✔
Concorrência - SQLite / MySQL        → ✔ ✔
  55 passaram, 0 falharam
```

Sem ele, aparece "(MySQL não testado...)" e rodam só os 41 testes do SQLite e da memória.

> **Atenção:** o `banco-teste.properties` precisa apontar para um banco **só de testes** (`loja_teste`). Os testes **apagam a tabela** antes de cada teste. Se apontar para o `loja`, você perde os seus produtos.

### Como instalar e configurar o MySQL no Windows

1. **Instale o MySQL Community Server** pelo https://dev.mysql.com/downloads/mysql/ (versão **8.4 LTS**, instalador `.msi`). Opção **Typical**.
2. **No MySQL Configurator** (abre depois da instalação):
   - **Type and Networking:** Development Computer, porta 3306.
   - **Accounts and Roles:** escolha a **senha do root** e anote.
   - **Windows Service:** deixe marcado "Configure MySQL Server as a Windows Service". O "Start at System Startup" é opcional (veja abaixo).
   - **Apply Configuration:** Execute → Finish.
3. **No DBeaver**, conecte como `root` (Nova Conexão → MySQL → `localhost:3306`).
   Se der `Public Key Retrieval is not allowed`, mude `allowPublicKeyRetrieval` para `true` em **Driver properties**.
4. **Rode o `mysql-setup.sql`** no DBeaver (abra o script, **troque a senha** e execute tudo com **Alt+X**). Ele cria:
   - o banco `loja` (de verdade) e o `loja_teste` (só para testes),
   - o usuário `crud`, que só tem acesso a esses dois bancos.

   > **Não use o `root` no código.** Se a senha vazar, a pessoa ganha acesso a tudo.
5. **Copie** `banco.properties.exemplo` → `banco.properties` e `banco-teste.properties.exemplo` → `banco-teste.properties`, com a senha do usuário `crud`.
6. Garanta que o `mysql-connector-j-9.6.0.jar` está na `lib` (link no `lib/LEIA-ME.txt`).
7. Rode o `RodarTestes`. Tem que dar **55 passaram**.

A tabela `produto` **não** precisa ser criada à mão: o `ProdutoDAOJdbc` cria sozinho na primeira vez.

### Ligar e desligar o MySQL (para não pesar no PC)

Parado, o MySQL quase não gasta processador, mas ocupa uns **400 MB de RAM** desde que liga. Se não quiser que ele ligue junto com o Windows, desmarque "Start at System Startup" e ligue só quando for estudar:

- **Pelo app Serviços:** `Win + R` → `services.msc` → **MySQL84** → botão direito → **Iniciar** / **Parar**.
- **Pelo terminal (como administrador):**
  ```bash
  net start MySQL84     # liga
  net stop MySQL84      # desliga
  ```

Se esquecer de ligar, o Java dá `Communications link failure`: é o jeito dele dizer "não tem ninguém atendendo na porta 3306".

### Diferenças que aparecem no uso

**O MySQL ignora acentos na busca, o SQLite não.**

| Busca | MySQL | SQLite |
|---|---|---|
| `tenis` acha `Tênis`? | Sim | Não |
| `TÊNIS` acha `Tênis`? | Sim | Não (o SQLite só ignora maiúsculas em letras **sem** acento) |

Os testes de contrato não pegaram isso porque usam nomes sem acento (Caneta, Caderno). **Os testes só garantem o que eles testam.**

**Acento na URL precisa ser codificado.** Um `curl` com `?nome=ção` escrito direto na URL não acha nada. O `ç` precisa virar `%C3%A7`. O navegador faz isso sozinho; no `curl`, use:

```bash
curl -G --data-urlencode "nome=ção" localhost:8080/produtos
```

### Pra pensar: connection pool

Cada método do DAO abre uma conexão nova. No SQLite é barato (abrir um arquivo). No MySQL, cada conexão é uma conversa pela rede, com login: com muitos pedidos, isso pesa. Projetos de verdade usam um **connection pool**: um grupo de conexões abertas que são reaproveitadas, a mesma ideia da thread pool da etapa 5.

---

## Erros que eu encontrei e o que aprendi com eles

| Problema | Causa | Lição |
|---|---|---|
| Validação "sumiu" depois de mover pro `Produto` | O construtor atribuía direto (`this.nome = nome`) e pulava os setters | O construtor deve **usar os setters** |
| Programa morria ao atualizar com preço negativo | O `atualizar` não tinha `try/catch` | Todo lugar que cria `Produto` precisa tratar a exceção |
| Busca por "Ca" achava só a Caneta, não o Caderno | `buscarPorNome` devolvia `Optional` e usava `if (rs.next())` | Vários resultados → `List` + `while` |
| Busca por "ca" funcionava no banco mas não na memória | `LIKE` do SQLite ignora maiúsculas, `contains` do Java não | Os dois DAOs têm que se comportar **igual** → `toLowerCase()` |
| Busca sem resultado não mostrava nada | `forEach` numa lista vazia não imprime nada | Sempre tratar o caso vazio |
| Trocar `>` por `>=` no `remover` | `executeUpdate()` nunca é negativo, então `>= 0` é sempre `true` | O programa "mente" sem dar erro → **testar o caso que deveria falhar** |
| `No suitable driver found` | O `.jar` não estava no classpath | Conferir a pasta `lib` e o `.vscode/settings.json` |
| API aceitou nome `" "` (só espaço) | `isEmpty()` não pega espaços, e o `trim()` do console escondia o bug | Usar `isBlank()` + `trim()` no **modelo**, sem depender da tela |
| `GET /produtos/total` dava "ID inválido" | A rota `/{id}` vinha antes da `/total` | Caso específico antes do genérico |
| Total voltava 6 em vez de 573 | Usei `COUNT` (conta produtos) em vez de `SUM` (soma quantidades) | Nomes claros (`totalItens`) evitam confusão |
| Texto que não é JSON voltou 400 | `lerTexto` não achou o campo e lançou `IllegalArgumentException` | 4xx = erro do cliente, 5xx = erro do servidor |
| `usarBanco(String) is undefined` | Copiei a pasta `test`, mas não o `ConnectionFactory` novo | Ao atualizar o projeto, conferir **todos** os arquivos que mudaram |
| `url = novaUrl` não compilava | A variável ainda era `final` | `final` trava o valor para sempre |
| Erro mostrava `RodarTestes` sem o pacote | O `sourcePaths` apontava para `test/br/com/crud/teste` | O `sourcePaths` aponta para onde os **pacotes começam** (`test`) |
| `Unresolved compilation problem` na hora de rodar | `onBuildFailureProceed: true` deixava rodar código que não compila | Erros de compilação ficam na aba **PROBLEMS** |
| Teste que comparava `0.1 + 0.2` com `0.3` | Não testava o meu código e falhava sempre | Um teste precisa conferir algo que **o meu programa** faz |
| Servidor continuava atendendo um pedido por vez | O `setExecutor` vinha **depois** do `start()` | Configurar tudo **antes** de ligar o servidor |
| Primeiro pedido instantâneo, os outros esperando 2s | O `sleep` estava **depois** do `responder` | Para simular operação lenta, o atraso vem **antes** da resposta |
| Memória perdia produtos com várias threads | Condição de corrida no `proximoId++` e no `ArrayList` | `synchronized` em **todos** os métodos que mexem na lista |
| JDBC falhava só no Windows com várias threads | `SQLITE_BUSY`: a espera de 3s na fila do SQLite acabava | `busy_timeout` maior. Concorrência depende da máquina |
| `Erro ao salvar produto` não dizia o motivo | O erro real estava embrulhado como causa | `e.getCause()` mostra o erro verdadeiro. Diagnosticar antes de consertar |
| README voltou à versão antiga depois de atualizado | O arquivo estava aberto no VS Code, que salvou a versão antiga por cima | Fechar a aba antes de alguém (ou algo) mudar o arquivo no disco |
| Pedido de 50 MB derrubava o servidor | `readAllBytes()` lia tudo para a memória (`OutOfMemoryError`) | Ler no máximo um limite com `readNBytes(LIMITE + 1)` → 413 |
| Nome com 4 mil letras deixava o cliente sem resposta | A regex do `Json` estourava a pilha (`StackOverflowError`) | Reescrever a regex sem recursão por letra. Testar casos extremos |
| Cliente esperava para sempre quando dava `OutOfMemoryError` | `Error` não é `Exception`, e nenhum `catch` pegava | `catch (Error e)` como rede de segurança, respondendo 500 |
| Nome de 150 letras ficava salvo mesmo com o erro | O `setNome` guardava o valor **antes** de conferir o tamanho | Valida tudo primeiro, altera por último |
| `"  " + 99 letras + "  "` era recusado | O tamanho era conferido antes do `trim()` | Conferir o valor **já limpo** |
| Os dois testes do limite usavam 123 e 124 letras | Não testavam a fronteira (100 aceito, 101 recusado) | Testar exatamente nos dois lados do limite |
| Comentário dizia 10s, o valor era 30s | Mudei o valor e esqueci o comentário | Comentário desatualizado engana quem lê |
| Sobraram `teste.db` e `teste.db-journal` na pasta | Os testes foram interrompidos no meio de uma gravação | Pode apagar: os testes criam de novo |
| Trocar só a URL para o MySQL deu `SQLSyntaxErrorException` | Cada banco tem seu dialeto: `AUTOINCREMENT` só existe no SQLite | Separar o SQL que muda por banco. A camada DAO concentra essas diferenças |
| `last_insert_rowid()` não funcionava no MySQL | É uma função só do SQLite | Usar o padrão do JDBC: `RETURN_GENERATED_KEYS` + `getGeneratedKeys()` |
| Projeto continuava no SQLite depois de "configurar" o MySQL | Coloquei a senha no `banco.properties.exemplo`, e não criei o `banco.properties` | O `.exemplo` é só modelo: **copiar** com o nome certo e colocar a senha na cópia |
| A senha iria para o GitHub | O `.exemplo` e o `mysql-setup.sql` não estão no `.gitignore` | Senha só em arquivo ignorado. Conferir que ele aparece acinzentado no VS Code |
| `mysql-setup.sql` criava o usuário `nome`, os `.exemplo` usavam `crud` | Troquei o nome em um arquivo e não nos outros | Os arquivos de configuração precisam combinar entre si |
| Busca por "tenis" achava "Tênis" no MySQL, mas não no SQLite | O MySQL compara ignorando acentos, o SQLite não | Diferenças de dialeto também aparecem no comportamento, não só na sintaxe |
| `curl` com `?nome=ção` não achava nada | Caracteres especiais na URL precisam ser codificados (`%C3%A7`) | Usar `curl -G --data-urlencode` |

---

## Glossário

| Termo | Significado |
|---|---|
| **CRUD** | Create, Read, Update, Delete: as 4 operações básicas com dados |
| **Model** | Classe que representa os dados (`Produto`) |
| **DAO** | Data Access Object: classe que sabe guardar e buscar dados |
| **Interface** | Contrato que diz quais métodos uma classe deve ter |
| **Framework** | Estrutura pronta que dita como o código é organizado (Spring, por exemplo). Este projeto não usa |
| **Biblioteca** | Código pronto que você chama quando precisa (o driver do SQLite, por exemplo) |
| **JDBC** | API padrão do Java para falar com bancos de dados |
| **Driver** | Biblioteca que traduz o JDBC para um banco específico |
| **Classpath** | Lista de lugares onde o Java procura classes e `.jar` |
| **Exceção** | Um erro que "sobe" pelo código até alguém capturar |
| **Stack trace** | O caminho que uma exceção percorreu, mostrado quando ela não é capturada |
| **SQL Injection** | Ataque que insere comandos SQL através dos dados digitados |
| **API** | Um "garçom": a forma como outros programas usam o seu sistema |
| **REST** | Estilo de API que usa endereços (URLs) + verbos HTTP |
| **HTTP** | O protocolo (a "língua") da web |
| **Endpoint / rota** | Um endereço da API, como `/produtos/3` |
| **JSON** | Formato de texto para mandar dados entre programas |
| **Status code** | Número que resume o resultado de um pedido (200, 404...) |
| **localhost** | O seu próprio computador |
| **Porta** | O "número da sala" onde o servidor atende (aqui, 8080) |
| **Teste automatizado** | Um programa que testa o programa e avisa se algo saiu diferente do esperado |
| **Asserção (assert)** | Uma conferência dentro do teste: "isso tem que ser igual àquilo" |
| **Thread** | Uma linha de execução: um "atendente" que faz uma tarefa |
| **Thread pool** | Uma equipe fixa de threads que vão pegando as tarefas da fila |
| **Concorrência** | Várias tarefas acontecendo ao mesmo tempo |
| **Condição de corrida** | Bug em que o resultado depende de qual thread "chega primeiro" |
| **`synchronized`** | Faz só uma thread por vez entrar no método (o "banheiro com chave") |
| **`SQLITE_BUSY`** | Erro do SQLite quando a espera na fila de escrita passa do limite |
| **`busy_timeout`** | Quanto tempo o SQLite espera na fila antes de desistir |
| **Causa (`getCause()`)** | O erro original guardado dentro de outro erro |
| **Robustez** | A capacidade do sistema de aguentar entradas absurdas ou mal-intencionadas sem cair |
| **`Error`** | Problema grave da máquina virtual (falta de memória, pilha cheia). Não é `Exception` |
| **`OutOfMemoryError`** | A memória do Java acabou |
| **`StackOverflowError`** | A pilha de chamadas de métodos encheu |
| **Teste de fronteira** | Teste exatamente no limite de uma regra, dos dois lados (100 e 101) |
| **413 Payload Too Large** | Código HTTP para "o que você mandou é grande demais" |
| **MySQL** | Banco de dados que roda como um servidor separado, com usuários e senhas |
| **Dialeto SQL** | O "sotaque" de cada banco: as partes do SQL que mudam de um para outro |
| **`.properties`** | Arquivo de configuração do Java, com linhas no formato `chave=valor` |
| **`.gitignore`** | Lista de arquivos que o Git não deve guardar (senhas, arquivos gerados) |
| **`getGeneratedKeys()`** | Jeito padrão do JDBC de pegar o id que o banco acabou de gerar |
| **`VARCHAR(n)`** | Texto com no máximo `n` caracteres |
| **`DECIMAL(10,2)`** | Número com casas decimais exatas (ideal para dinheiro) |
| **Serviço do Windows** | Programa que roda em segundo plano, como o MySQL, e pode ligar junto com o PC |
| **Connection pool** | Grupo de conexões com o banco abertas e reaproveitadas |

---

## Próximos passos

- [x] Etapa 1: CRUD no console com lista em memória
- [x] Etapa 2: persistência com SQLite e JDBC
- [x] Etapa 3: API REST com `HttpServer`
- [x] Etapa 4: testes automatizados (sem JUnit)
- [x] Etapa 5: atender vários pedidos ao mesmo tempo (thread pool)
- [x] Etapa 6: robustez (limite do corpo, regex, `catch (Error)`, limite do nome)
- [x] Etapa 7: suporte a MySQL, com configuração no `banco.properties`
- [ ] Teste de contrato com acentos (e decidir como os DAOs devem se comportar)
- [ ] Connection pool para o MySQL
