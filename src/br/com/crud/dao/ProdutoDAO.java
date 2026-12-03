package br.com.crud.dao;

import br.com.crud.model.Produto;
import java.util.List;
import java.util.Optional;

// O "contrato" do CRUD: Create, Read, Update, Delete
public interface ProdutoDAO {
    Produto salvar(Produto p);              // Create
    List<Produto> listarTodos();            // Read (todos)
    int totalItens();                            // Read (total)
    Optional<Produto> buscarPorId(int id);  // Read (um)
    List<Produto> buscarPorNome(String nome); // Read (um)
    boolean atualizar(Produto p);           // Update
    boolean remover(int id);                // Delete
}
