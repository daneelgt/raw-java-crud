package br.com.crud.dao;

import br.com.crud.model.Produto;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Implementação que guarda tudo numa lista (some quando o programa fecha)
// banco de dados em memória (não é persistente)

public class ProdutoDAOMemoria implements ProdutoDAO {
    private final List<Produto> produtos = new ArrayList<>();
    private int proximoId = 1;
    
    //synchronized para evitar problemas de concorrência (vários clientes ao mesmo tempo)

    @Override
    public synchronized Produto salvar(Produto p) {
        p.setId(proximoId++);
        produtos.add(p);
        return p;
    }

    @Override
    public List<Produto> listarTodos() {
        return new ArrayList<>(produtos); // devolve uma cópia
    }

    @Override
    public synchronized int totalItens() {
        return produtos.stream()
                .mapToInt(Produto::getQuantidadeItens)
                .sum();
    }

    @Override
    public synchronized Optional<Produto> buscarPorId(int id) {
        return produtos.stream()
        .filter(p -> p.getId() == id)
        .findFirst();
    }

    @Override
    public synchronized List<Produto> buscarPorNome(String nome){
        return produtos.stream()
        .filter(p -> p.getNome().toLowerCase().contains(nome.toLowerCase()))
        .toList();
    }

    @Override
    public synchronized boolean atualizar(Produto p) {
        Optional<Produto> existente = buscarPorId(p.getId());
        if (existente.isEmpty()) return false;
        existente.get().setNome(p.getNome());
        existente.get().setPreco(p.getPreco());
        existente.get().setQuantidadeItens(p.getQuantidadeItens());
        return true;
    }

    @Override
    public synchronized boolean remover(int id) {
        return produtos.removeIf(p -> p.getId() == id);
    }
}
