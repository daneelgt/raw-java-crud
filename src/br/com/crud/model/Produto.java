package br.com.crud.model;

// O QUE é um produto (os dados)

public class Produto {
    private int id;
    private String nome;
    private double preco;
    private int quantidadeItens;

    public Produto() {}

    public Produto(String nome, double preco, int quantidade) {
        setNome(nome);
        setPreco(preco);
        setQuantidadeItens(quantidade);
    }

    public int getQuantidadeItens() { return quantidadeItens; }
    public void setQuantidadeItens(int quantidadeItens) { 
        if (quantidadeItens < 0)
            throw new IllegalArgumentException("Quantidade não pode ser negativa.");
        this.quantidadeItens = quantidadeItens; 
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { 
        // recusar nomes maiores que 100 caracteres
        if ( nome == null || nome.isBlank())
            throw new IllegalArgumentException("Nome não pode ser vazio.");
        String limpo = nome.trim();
        if (limpo.length() > 100)
            throw new IllegalArgumentException("Nome não pode ter mais de 100 caracteres.");
        this.nome = limpo;
    }

        
    public double getPreco() { return preco; }
    public void setPreco(double preco) {
        if (preco < 0)
            throw new IllegalArgumentException("Preço não pode ser negativo.");
        this.preco = preco; 
    }

    @Override
    public String toString() {
        return String.format("#%d | %-20s | R$ %.2f | Qtd: %d", id, nome, preco, quantidadeItens);
    }

}
