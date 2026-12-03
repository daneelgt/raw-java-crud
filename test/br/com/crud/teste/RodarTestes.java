package br.com.crud.teste;

import br.com.crud.dao.ConnectionFactory;
import br.com.crud.dao.ProdutoDAOJdbc;
import br.com.crud.dao.ProdutoDAOMemoria;
import br.com.crud.dao.ProdutoDAO;
import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

// Ponto de entrada dos testes. Roda tudo e mostra um resumo no final.
public class RodarTestes {
    private static final String BANCO_TESTE = "teste.db";
    private static final String BANCO_TESTE_MYSQL = "banco-teste.properties";

    private int passaram = 0;
    private int falharam = 0;

    // Roda UM teste: se o código terminar sem erro, passou.
    public void teste(String nome, Runnable codigo) {
        try {
            codigo.run();
            passaram++;
            System.out.println("  ✔ " + nome);
        } catch (AssertionError e) {
            falharam++;
            System.out.println("  ✘ " + nome);
            System.out.println("        " + e.getMessage());
        } catch (Exception e) {
            falharam++;
            System.out.println("  ✘ " + nome);
            System.out.println("        erro inesperado: " + e);
        }
    }

    // Apaga a tabela do MySQL de teste e cria um DAO novo (que recria a tabela vazia)
    private static ProdutoDAO daoMySqlVazio() {
        try (Connection conn = ConnectionFactory.getConnection();
             Statement st = conn.createStatement()) {
            st.execute("DROP TABLE IF EXISTS produto");
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao limpar o banco de teste do MySQL", e);
        }
        return new ProdutoDAOJdbc();
    }

    public static void main(String[] args) {
        RodarTestes r = new RodarTestes();

        // Os testes usam um banco SEPARADO, para não bagunçar o produtos.db
        ConnectionFactory.usarBanco("jdbc:sqlite:" + BANCO_TESTE);

        System.out.println("\nProduto (validação)");
        ProdutoTeste.registrar(r);

        System.out.println("\nProdutoDAO - versão em memória");
        ProdutoDAOTeste.registrar(r, "Memória", ProdutoDAOMemoria::new);

        System.out.println("\nProdutoDAO - versão com SQLite");
        ProdutoDAOTeste.registrar(r, "SQLite", () -> {
            new File(BANCO_TESTE).delete();   // apaga o banco de teste -> começa vazio
            return new ProdutoDAOJdbc();      // o construtor cria a tabela de novo
        });

        System.out.println("\nConcorrência (várias threads ao mesmo tempo)");
        ConcorrenciaTeste.registrar(r, "Memória", ProdutoDAOMemoria::new);
        ConcorrenciaTeste.registrar(r, "SQLite", () -> {
            new File(BANCO_TESTE).delete();
            return new ProdutoDAOJdbc();
        });

        new File(BANCO_TESTE).delete();       // limpa a bagunça no final

        // MySQL: só roda se existir o arquivo banco-teste.properties.
        // Tenho que usar um banco SÓ para testes (ex.: loja_teste), porque a tabela é apagada!
        if (ConnectionFactory.carregarConfiguracao(BANCO_TESTE_MYSQL)) {
            System.out.println("\nProdutoDAO - versão com MySQL (" + ConnectionFactory.descricao() + ")");
            ProdutoDAOTeste.registrar(r, "MySQL", RodarTestes::daoMySqlVazio);

            System.out.println("\nConcorrência - MySQL");
            ConcorrenciaTeste.registrar(r, "MySQL", RodarTestes::daoMySqlVazio);
        } else {
            System.out.println("\n(MySQL não testado: crie o arquivo " + BANCO_TESTE_MYSQL + " para testar)");
        }

        System.out.println("\n----------------------------------------");
        System.out.println("  " + r.passaram + " passaram, " + r.falharam + " falharam");
        System.out.println("----------------------------------------");

        // Código de saída: 0 = tudo certo, 1 = algo falhou.
        // Ferramentas automáticas usam isso para saber se pode continuar.
        System.exit(r.falharam == 0 ? 0 : 1);
    }
}
