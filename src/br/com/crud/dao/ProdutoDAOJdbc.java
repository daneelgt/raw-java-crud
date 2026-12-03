package br.com.crud.dao;

import br.com.crud.model.Produto;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Mesma interface da versão em memória, mas agora os dados vão para o banco
public class ProdutoDAOJdbc implements ProdutoDAO {

    public ProdutoDAOJdbc() {
        criarTabelaSeNaoExistir();
    }

    private void criarTabelaSeNaoExistir() {
        String sql = """
            CREATE TABLE IF NOT EXISTS produto (
                id               INTEGER PRIMARY KEY AUTOINCREMENT,
                nome             TEXT    NOT NULL,
                preco            REAL    NOT NULL,
                quantidade_itens INTEGER NOT NULL
            )
            """;
        try (Connection conn = ConnectionFactory.getConnection();
             Statement st = conn.createStatement()) {
            st.execute(sql);
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao criar a tabela", e);
        }
    }

    // CREATE
    @Override
    public Produto salvar(Produto p) {
        String sql = "INSERT INTO produto (nome, preco, quantidade_itens) VALUES (?, ?, ?)";
        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, p.getNome());
            ps.setDouble(2, p.getPreco());
            ps.setInt(3, p.getQuantidadeItens());
            ps.executeUpdate();

            // Pergunta ao SQLite qual id ele acabou de gerar
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
                if (rs.next()) p.setId(rs.getInt(1));
            }
            return p;
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao salvar produto", e);
        }
    }

    // READ (todos)
    @Override
    public List<Produto> listarTodos() {
        String sql = "SELECT * FROM produto ORDER BY id";
        List<Produto> lista = new ArrayList<>();
        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(montarProduto(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao listar produtos", e);
        }
    }

    // READ (total)
    @Override
    public int totalItens() {
        // COALESCE retorna 0 se não houver produtos, em vez de NULL
        // SELECT SUM(quantidade_itens) FROM produto;  -- retorna NULL se não houver produtos
        // COUNT e SUM respondem perguntas diferentes, e o nome do método ajuda a não confundir.
        String sql = "SELECT COALESCE(SUM(quantidade_itens), 0) FROM produto";
        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao contar produtos", e);
        }
    }

    // READ (um)
    @Override
    public Optional<Produto> buscarPorId(int id) {
        String sql = "SELECT * FROM produto WHERE id = ?";
        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(montarProduto(rs));
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao buscar produto", e);
        }
    }

    // READ (um)
    @Override
    public List<Produto> buscarPorNome(String nome) {
        String sql = "SELECT * FROM produto WHERE nome LIKE ?";
        List<Produto> lista = new ArrayList<>();
        try (Connection conn = ConnectionFactory.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + nome + "%");
            try (ResultSet rs = ps.executeQuery()){
                while(rs.next()) {
                    lista.add(montarProduto(rs));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao buscar produto", e);
        }
    }

    // UPDATE
    @Override
    public boolean atualizar(Produto p) {
        String sql = "UPDATE produto SET nome = ?, preco = ?, quantidade_itens = ? WHERE id = ?";
        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, p.getNome());
            ps.setDouble(2, p.getPreco());
            ps.setInt(3, p.getQuantidadeItens());
            ps.setInt(4, p.getId());
            return ps.executeUpdate() > 0; // quantas linhas foram alteradas
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao atualizar produto", e);
        }
    }

    // DELETE
    @Override
    public boolean remover(int id) {
        String sql = "DELETE FROM produto WHERE id = ?";
        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao remover produto", e);
        }
    }

    // Converte a linha atual do ResultSet em um objeto Produto
    private Produto montarProduto(ResultSet rs) throws SQLException {
        Produto p = new Produto(
            rs.getString("nome"),
            rs.getDouble("preco"),
            rs.getInt("quantidade_itens"));
        p.setId(rs.getInt("id"));
        return p;
    }
}
