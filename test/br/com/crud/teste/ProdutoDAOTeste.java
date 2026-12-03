package br.com.crud.teste;

import br.com.crud.dao.ProdutoDAO;
import br.com.crud.model.Produto;
import java.util.List;
import java.util.function.Supplier;

// Testa o CONTRATO do ProdutoDAO.
// Os MESMOS testes rodam nas duas implementações (memória e banco).
// Se uma delas se comportar diferente da outra, algum teste falha.
public class ProdutoDAOTeste {

    // "fabrica" cria um DAO novo e VAZIO para cada teste,
    // assim um teste não interfere no outro.
    public static void registrar(RodarTestes r, String nomeDAO, Supplier<ProdutoDAO> fabrica) {
        String p = "[" + nomeDAO + "] ";

        r.teste(p + "DAO novo começa vazio", () -> {
            ProdutoDAO dao = fabrica.get();
            Verifica.igual(0, dao.listarTodos().size(), "quantidade de produtos");
            Verifica.igual(0, dao.totalItens(), "total de itens");
        });

        r.teste(p + "salvar gera ids diferentes", () -> {
            ProdutoDAO dao = fabrica.get();
            Produto a = dao.salvar(new Produto("Caneta", 2, 10));
            Produto b = dao.salvar(new Produto("Caderno", 15, 5));
            Verifica.verdadeiro(a.getId() > 0, "id da Caneta deveria ser maior que 0");
            Verifica.verdadeiro(a.getId() != b.getId(), "ids deveriam ser diferentes");
        });

        r.teste(p + "buscarPorId encontra o produto salvo", () -> {
            ProdutoDAO dao = fabrica.get();
            Produto salvo = dao.salvar(new Produto("Caneta", 2.5, 10));
            Produto achado = dao.buscarPorId(salvo.getId()).orElseThrow();
            Verifica.igual("Caneta", achado.getNome(), "nome");
            Verifica.igual(2.5, achado.getPreco(), "preço");
            Verifica.igual(10, achado.getQuantidadeItens(), "quantidade");
        });

        r.teste(p + "buscarPorId com id inexistente devolve vazio", () -> {
            ProdutoDAO dao = fabrica.get();
            Verifica.verdadeiro(dao.buscarPorId(999).isEmpty(), "deveria ser Optional vazio");
        });

        r.teste(p + "listarTodos devolve todos, na ordem em que foram salvos", () -> {
            ProdutoDAO dao = fabrica.get();
            dao.salvar(new Produto("A", 1, 1));
            dao.salvar(new Produto("B", 1, 1));
            dao.salvar(new Produto("C", 1, 1));
            List<Produto> todos = dao.listarTodos();
            Verifica.igual(3, todos.size(), "quantidade");
            Verifica.igual("A", todos.get(0).getNome(), "primeiro");
            Verifica.igual("C", todos.get(2).getNome(), "último");
        });

        r.teste(p + "buscarPorNome acha VÁRIOS produtos pelo trecho", () -> {
            ProdutoDAO dao = fabrica.get();
            dao.salvar(new Produto("Caneta", 1, 1));
            dao.salvar(new Produto("Caderno", 1, 1));
            dao.salvar(new Produto("Borracha", 1, 1));
            Verifica.igual(2, dao.buscarPorNome("Ca").size(), "buscando \"Ca\"");
        });

        r.teste(p + "buscarPorNome ignora maiúsculas/minúsculas", () -> {
            ProdutoDAO dao = fabrica.get();
            dao.salvar(new Produto("Caneta", 1, 1));
            Verifica.igual(1, dao.buscarPorNome("ca").size(), "buscando \"ca\" (minúsculo)");
            Verifica.igual(1, dao.buscarPorNome("CANETA").size(), "buscando \"CANETA\" (maiúsculo)");
        });

        r.teste(p + "buscarPorNome sem resultado devolve lista vazia", () -> {
            ProdutoDAO dao = fabrica.get();
            dao.salvar(new Produto("Caneta", 1, 1));
            Verifica.igual(0, dao.buscarPorNome("xyz").size(), "buscando \"xyz\"");
        });

        r.teste(p + "totalItens SOMA as quantidades (não conta produtos)", () -> {
            ProdutoDAO dao = fabrica.get();
            dao.salvar(new Produto("Caneta", 1, 10));
            dao.salvar(new Produto("Caderno", 1, 5));
            Verifica.igual(15, dao.totalItens(), "10 + 5");
        });

        r.teste(p + "atualizar muda os dados", () -> {
            ProdutoDAO dao = fabrica.get();
            Produto salvo = dao.salvar(new Produto("Caneta", 2, 10));
            Produto novo = new Produto("Caneta Azul", 3, 12);
            novo.setId(salvo.getId());
            Verifica.verdadeiro(dao.atualizar(novo), "atualizar deveria devolver true");
            Produto achado = dao.buscarPorId(salvo.getId()).orElseThrow();
            Verifica.igual("Caneta Azul", achado.getNome(), "nome");
            Verifica.igual(3.0, achado.getPreco(), "preço");
            Verifica.igual(12, achado.getQuantidadeItens(), "quantidade");
        });

        r.teste(p + "atualizar id inexistente devolve false", () -> {
            ProdutoDAO dao = fabrica.get();
            Produto fantasma = new Produto("X", 1, 1);
            fantasma.setId(999);
            Verifica.igual(false, dao.atualizar(fantasma), "atualizar id 999");
        });

        r.teste(p + "remover apaga o produto", () -> {
            ProdutoDAO dao = fabrica.get();
            Produto salvo = dao.salvar(new Produto("Caneta", 1, 1));
            Verifica.verdadeiro(dao.remover(salvo.getId()), "remover deveria devolver true");
            Verifica.verdadeiro(dao.buscarPorId(salvo.getId()).isEmpty(), "produto ainda existe");
        });

        r.teste(p + "remover id inexistente devolve false (o teste do >=)", () -> {
            ProdutoDAO dao = fabrica.get();
            Verifica.igual(false, dao.remover(999), "remover id 999");
        });
    }
}
