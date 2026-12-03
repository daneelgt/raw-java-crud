package br.com.crud.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// Único lugar que sabe ONDE está o banco.
// Para trocar de banco, basta mudar a URL (e o driver na pasta lib).
public class ConnectionFactory {
    private static String url= "jdbc:sqlite:produtos.db";
    // MySQL seria:      "jdbc:mysql://localhost:3306/loja"  (+ usuário e senha)
    // PostgreSQL seria: "jdbc:postgresql://localhost:5432/loja"

    public static void usarBanco(String novaUrl){
        url = novaUrl;
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url + "?busy_timeout=30000"); // timeout de 30s para evitar "database is locked" no SQLite
    }
}
