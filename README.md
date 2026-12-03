# raw-java-crud

Um CRUD de produtos em **Java puro**: sem Spring, sem Hibernate, sem framework nenhum.

Eu queria entender o que acontece por baixo dos panos antes de deixar um framework fazer tudo por mim. Então fiz na mão: banco de dados, servidor web, JSON, testes, threads... tudo. A inspiração veio do **raw-clang-crud**, um CRUD feito na unha em C. Pensei: "e se eu fizer o mesmo em Java?"

Foi um projeto de estudo, construído em 7 etapas. Cada etapa quebrou alguma coisa, e cada coisa quebrada me ensinou algo. Anotei tudo no **[diário de aprendizado](docs/APRENDIZADO.md)**.

## O que tem aqui

- Menu no console **e** uma API REST, com o `HttpServer` que já vem no Java
- Banco **SQLite** ou **MySQL**, via JDBC puro
- JSON lido e escrito na mão, sem biblioteca
- Validação dentro do modelo (sem produto com preço negativo ou nome vazio)
- Servidor que atende vários pedidos ao mesmo tempo (thread pool)
- Proteção contra pedidos gigantes, que derrubavam o servidor
- 41 testes automatizados (55 com MySQL), sem JUnit, com um "mini JUnit" feito por mim

## Rodando

Você precisa do **Java 17+** e do driver do SQLite na pasta `lib`. O link está no [`lib/LEIA-ME.txt`](lib/LEIA-ME.txt). Não precisa instalar o SQLite: o driver já traz ele dentro.

**No VS Code:** abre a pasta e roda um destes:
- `Main.java` → menu no console
- `Servidor.java` → API em `http://localhost:8080/produtos`
- `RodarTestes.java` → os testes

**No terminal (Git Bash):**

```bash
javac -d out -cp "lib/*" $(find src test -name "*.java")

java -cp "out;lib/*" br.com.crud.app.Main           # console
java -cp "out;lib/*" br.com.crud.web.Servidor       # API
java -cp "out;lib/*" br.com.crud.teste.RodarTestes  # testes
```

> No Windows o separador é `;`, no Linux e no Mac é `:`.

Deu `No suitable driver found`? O VS Code não está achando o `.jar`. Confere se o `.vscode/settings.json` tem `"src", "test"` no `sourcePaths` e `"lib/**/*.jar"` no `referencedLibraries`, e roda `Ctrl+Shift+P` → **Java: Clean Java Language Server Workspace**.

## Usando a API

| Pedido | O que faz |
|---|---|
| `GET /produtos` | lista tudo |
| `GET /produtos?nome=ca` | busca por um pedaço do nome |
| `GET /produtos/3` | mostra o produto 3 |
| `GET /produtos/total` | soma de todos os itens em estoque |
| `POST /produtos` | cria um produto |
| `PUT /produtos/3` | atualiza o produto 3 |
| `DELETE /produtos/3` | remove o produto 3 |

```bash
curl -X POST localhost:8080/produtos -d '{"nome":"Caneta","preco":2.5,"quantidadeItens":10}'
curl localhost:8080/produtos
```

Tem mais exemplos no [`testesHTTP.md`](testesHTTP.md). Se você nunca mexeu com API, o diário tem uma [explicação do zero](docs/APRENDIZADO.md#etapa-3-a-api-explicada-do-zero) (com garçom e restaurante).

## Quer usar MySQL?

É opcional. Sem configurar nada, o projeto usa o SQLite.

1. Instala o MySQL e roda o [`mysql-setup.sql`](mysql-setup.sql), trocando a senha antes
2. Copia `banco.properties.exemplo` pra `banco.properties` e coloca a senha lá
3. Põe o driver do MySQL na `lib`

O `banco.properties` não vai pro Git, então a sua senha fica só no seu PC. O passo a passo completo está na [etapa 7 do diário](docs/APRENDIZADO.md#etapa-7-migrando-para-o-mysql).

## Como foi construído

| Etapa | O que fiz |
|---|---|
| [1](docs/APRENDIZADO.md#etapa-1-camadas-modelo-e-validação) | Menu no console, com os dados numa lista em memória |
| [2](docs/APRENDIZADO.md#etapa-2-banco-de-dados-com-jdbc) | Troquei a lista por um banco SQLite de verdade |
| [3](docs/APRENDIZADO.md#etapa-3-a-api-explicada-do-zero) | Troquei o console por uma API REST |
| [4](docs/APRENDIZADO.md#etapa-4-testes-automatizados) | Testes automatizados (que acharam bugs na hora) |
| [5](docs/APRENDIZADO.md#etapa-5-vários-pedidos-ao-mesmo-tempo-threads) | Vários pedidos ao mesmo tempo, e os bugs de concorrência que vieram junto |
| [6](docs/APRENDIZADO.md#etapa-6-robustez) | Tentei derrubar meu próprio servidor, consegui, e consertei |
| [7](docs/APRENDIZADO.md#etapa-7-migrando-para-o-mysql) | Suporte a MySQL |

## O que eu mais aprendi

- **Separar em camadas vale a pena.** Troquei a lista pelo banco, o console pela web e o SQLite pelo MySQL sem reescrever o resto.
- **A regra mora no modelo.** Se o `Produto` não aceita preço negativo, não importa se o pedido veio do console, da API ou do banco.
- **Testa o caso que deveria falhar.** Um `>=` no lugar de `>` não dá erro nenhum, o programa só começa a mentir.
- **Bug de concorrência às vezes aparece, às vezes não.** Um teste que passa uma vez não prova nada. E um deles só aparecia no Windows.
- **Nunca confia no que o cliente manda.** Um pedido de 50 MB derrubou meu servidor.
- **"É só trocar a URL" é mentira.** Cada banco tem o seu sotaque de SQL.
- **Senha não vai no código.** Muito menos num repositório público.

A lista completa (com uns 40 erros que eu cometi no caminho) está no [diário](docs/APRENDIZADO.md#erros-que-eu-encontrei-e-o-que-aprendi-com-eles).

## Estrutura

```
src/br/com/crud/
├── model/   Produto: os dados e as regras
├── dao/     onde os dados são guardados (memória, SQLite ou MySQL)
├── app/     o menu do console
└── web/     o servidor e a API
test/        os testes
docs/        o diário de aprendizado
```

## Próximos passos

- [ ] Teste com acentos: hoje o MySQL acha "Tênis" buscando "tenis", e o SQLite não
- [ ] Connection pool pro MySQL, pra não abrir uma conexão nova a cada pedido
