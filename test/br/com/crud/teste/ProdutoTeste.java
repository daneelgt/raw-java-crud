package br.com.crud.teste;

import br.com.crud.model.Produto;

// Testa as REGRAS do Produto (validação), sem banco nem tela.
public class ProdutoTeste {

    public static void registrar(RodarTestes r) {

        r.teste("Produto válido é criado com os valores certos", () -> {
            Produto p = new Produto("Caneta", 2.5, 10);
            Verifica.igual("Caneta", p.getNome(), "nome");
            Verifica.igual(2.5, p.getPreco(), "preço");
            Verifica.igual(10, p.getQuantidadeItens(), "quantidade");
        });

        r.teste("Nome com espaços nas pontas é limpo (trim)", () -> {
            Produto p = new Produto("  Caneta  ", 1, 1);
            Verifica.igual("Caneta", p.getNome(), "nome deveria vir sem espaços");
        });

        r.teste("Preço zero e quantidade zero são permitidos", () -> {
            Produto p = new Produto("Brinde", 0, 0);
            Verifica.igual(0.0, p.getPreco(), "preço");
            Verifica.igual(0, p.getQuantidadeItens(), "quantidade");
        });

        r.teste("Nome vazio é recusado", () ->
            Verifica.lancaExcecao(IllegalArgumentException.class,
                () -> new Produto("", 1, 1), "nome \"\" deveria ser recusado"));

        r.teste("Nome com mais de 100 caracteres é recusado", () -> { 
                Produto p = new Produto("A".repeat(100), 1, 1);
                Verifica.igual(100, p.getNome().length(), "tamanho do nome");
        });

        r.teste("Nome com 101 caracteres é recusado", () -> 
            Verifica.lancaExcecao(IllegalArgumentException.class,
                () -> new Produto("A".repeat(101), 1, 1), "101 caracteres"));

        r.teste("setNome inválido não altera o nome antigo", () -> {
            Produto p = new Produto("Caneta", 1, 1);
            Verifica.lancaExcecao(IllegalArgumentException.class,
                () -> p.setNome("A".repeat(150)), "nome de 150");
                Verifica.igual("Caneta", p.getNome(), "o nome antigo deveria continuar");
            });

        r.teste("Nome só com espaços é recusado (o bug que a API achou)", () ->
            Verifica.lancaExcecao(IllegalArgumentException.class,
                () -> new Produto("   ", 1, 1), "nome \"   \" deveria ser recusado"));

        r.teste("Nome null é recusado", () ->
            Verifica.lancaExcecao(IllegalArgumentException.class,
                () -> new Produto(null, 1, 1), "nome null deveria ser recusado"));

        r.teste("Preço negativo é recusado", () ->
            Verifica.lancaExcecao(IllegalArgumentException.class,
                () -> new Produto("Caneta", -0.01, 1), "preço -0.01 deveria ser recusado"));

        r.teste("preço com centavos é guardado certo", () -> {
            Produto p = new Produto("Caneta", 2.99, 1);
            Verifica.igual(2.99, p.getPreco(), "preço");
        });
        
        r.teste("Quantidade negativa é recusada", () ->
            Verifica.lancaExcecao(IllegalArgumentException.class,
                () -> new Produto("Caneta", 1, -1), "quantidade -1 deveria ser recusada"));

        r.teste("Setter também valida (não só o construtor)", () -> {
            Produto p = new Produto("Caneta", 1, 1);
            Verifica.lancaExcecao(IllegalArgumentException.class,
                () -> p.setPreco(-5), "setPreco(-5) deveria ser recusado");
            Verifica.igual(1.0, p.getPreco(), "o preço antigo deveria continuar");
        });
    }
}
