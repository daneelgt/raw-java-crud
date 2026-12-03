package br.com.crud.dao;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

// Único lugar que sabe ONDE está o banco e COMO entrar nele.
//
// Se existir o arquivo banco.properties na pasta do projeto, usa o banco
// configurado lá (ex.: MySQL). Se não existir, usa o SQLite (produtos.db).
public class ConnectionFactory {
    private static String url = "jdbc:sqlite:produtos.db";
    private static String usuario = null;
    private static String senha = null;

    // Roda uma vez, quando a classe é usada pela primeira vez
    static {
        carregarConfiguracao("banco.properties");
    }

    // Lê url, usuario e senha de um arquivo .properties.
    // Devolve false se o arquivo não existir (aí continua com o banco atual).
    public static boolean carregarConfiguracao(String arquivo) {
        File f = new File(arquivo);
        if (!f.exists()) return false;

        Properties p = new Properties();
        try (InputStreamReader in = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) {
            p.load(in);
        } catch (IOException e) {
            throw new RuntimeException("Erro ao ler " + arquivo, e);
        }

        String novaUrl = p.getProperty("url");
        if (novaUrl == null || novaUrl.isBlank())
            throw new RuntimeException("O arquivo " + arquivo + " precisa ter a linha url=...");

        usarBanco(novaUrl.trim(), p.getProperty("usuario"), p.getProperty("senha"));
        return true;
    }

    // Banco sem usuário e senha (SQLite)
    public static void usarBanco(String novaUrl) {
        usarBanco(novaUrl, null, null);
    }

    // Banco com usuário e senha (MySQL, PostgreSQL...)
    public static void usarBanco(String novaUrl, String novoUsuario, String novaSenha) {
        url = novaUrl;
        usuario = novoUsuario;
        senha = novaSenha;
    }

    public static boolean ehSqlite() {
        return url.startsWith("jdbc:sqlite:");
    }

    // Para mostrar qual banco está em uso, SEM mostrar a senha
    public static String descricao() {
        return url + (usuario != null ? " (usuário: " + usuario + ")" : "");
    }

    public static Connection getConnection() throws SQLException {
        if (ehSqlite()) {
            // busy_timeout é uma opção só do SQLite: espera até 30s se o banco estiver ocupado
            return DriverManager.getConnection(url + "?busy_timeout=30000");
        }
        return DriverManager.getConnection(url, usuario, senha);
    }
}
