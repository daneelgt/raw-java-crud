package br.com.crud.web;

import br.com.crud.dao.ConnectionFactory;
import br.com.crud.dao.ProdutoDAO;
import br.com.crud.dao.ProdutoDAOJdbc;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Ponto de entrada da versão web. Substitui o Main do console.
public class Servidor {
    public static void main(String[] args) throws IOException {
        int porta = 8080;
        int quantidadeThreads = 10;
        ProdutoDAO dao = new ProdutoDAOJdbc();   // o MESMO DAO do console

        HttpServer server = HttpServer.create(new InetSocketAddress(porta), 0);
        server.createContext("/produtos", new ProdutoHandler(dao));
        ExecutorService equipe = Executors.newFixedThreadPool(quantidadeThreads); // para atender várias requisições ao mesmo tempo
        server.setExecutor(equipe); // define a equipe de threads para o servidor
        server.start();


        System.out.println("Servidor rodando em http://localhost:" + porta + "/produtos");
        System.out.println("Banco: " + ConnectionFactory.descricao());
        System.out.println("Ctrl+C para parar.");
    }
}
