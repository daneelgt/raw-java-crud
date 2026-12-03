## Criar
`curl -X POST localhost:8080/produtos -d '{"nome":"Caneta","preco":2.5,"quantidadeItens":10}'`

## Listar
`curl localhost:8080/produtos`

## Atualizar o id 1
`curl -X PUT localhost:8080/produtos/1 -d '{"nome":"Caneta Azul","preco":3.90,"quantidadeItens":12}'`

## Remover o id 1 (-i mostra o código de status)
`curl -i -X DELETE localhost:8080/produtos/1`

## Testar a validação
`curl -i -X POST localhost:8080/produtos -d '{"nome":"","preco":2,"quantidadeItens":1}'`


## Total de Itens
`curl localhost:8080/produtos/total`
