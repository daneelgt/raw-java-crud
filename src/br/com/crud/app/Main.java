package br.com.crud.app;

import br.com.crud.dao.ProdutoDAO;
import br.com.crud.dao.ProdutoDAOJdbc;
import br.com.crud.model.Produto;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final Scanner sc = new Scanner(System.in);
    private static final ProdutoDAO dao = new ProdutoDAOJdbc(); // era: new ProdutoDAOMemoria();

    public static void main(String[] args) {
        int opcao;
        do {
            System.out.println("\n=== CRUD de Produtos ===");
            System.out.println("1 - Cadastrar");
            System.out.println("2 - Listar");
            System.out.println("3 - Buscar por ID");
            System.out.println("6 - Buscar por Nome");
            System.out.println("4 - Atualizar");
            System.out.println("5 - Remover");
            System.out.println("0 - Sair");
            opcao = lerInt("Opção: ");

            switch (opcao) {
                case 1 -> cadastrar();
                case 2 -> listar();
                case 3 -> buscar();
                case 6 -> buscarPorNome();
                case 4 -> atualizar();
                case 5 -> remover();
                case 0 -> System.out.println("Até mais!");
                default -> System.out.println("Opção inválida.");
            }
        } while (opcao != 0);
    }

    private static void cadastrar() {
        String nome = lerTexto("Nome: ");
        double preco = lerDouble("Preço: ");
        int quantidade = lerInt("Quantidade: ");
    
        try {
            Produto p = dao.salvar(new Produto(nome, preco, quantidade));
            System.out.println("Cadastrado: " + p);
        }catch(IllegalArgumentException e) {
            System.out.println("Erro: " + e.getMessage());
        }
    }

    private static void listar() {
        List<Produto> lista = dao.listarTodos();
        if (lista.isEmpty()) System.out.println("Nenhum produto cadastrado.");
        else lista.forEach(System.out::println);
    }

    private static void buscar() {
        int id = lerInt("ID: ");
        dao.buscarPorId(id).ifPresentOrElse(
            System.out::println,
            () -> System.out.println("Produto não encontrado."));
    }

    private static void buscarPorNome() {
        String nome = lerTexto("Nome: ");
        List<Produto> lista = dao.buscarPorNome(nome);
        if(lista.isEmpty()) { 
            System.out.println("Produto não encontrado.");
        } else {
            lista.forEach(System.out::println);
        }
    }

    private static void atualizar() {
        int id = lerInt("ID do produto: ");
        if (dao.buscarPorId(id).isEmpty()) {
            System.out.println("Produto não encontrado.");
            return;
        }
        try{
            Produto p = new Produto(lerTexto("Novo nome: "), lerDouble("Novo preço: "), lerInt("Nova quantidade: "));
            p.setId(id);
            dao.atualizar(p);
            System.out.println("Atualizado!");
        }catch(IllegalArgumentException e) {
            System.out.println("Erro: " + e.getMessage());
            return;
        }
        
    }

    private static void remover() {
        int id = lerInt("ID: ");
        System.out.println(dao.remover(id) ? "Removido!" : "Produto não encontrado.");
    }

    // --- Leitura segura do teclado ---
    private static String lerTexto(String msg) {
        System.out.print(msg);
        return sc.nextLine().trim();
    }

    private static int lerInt(String msg) {
        while (true) {
            try { return Integer.parseInt(lerTexto(msg)); }
            catch (NumberFormatException e) { System.out.println("Digite um número inteiro."); }
        }
    }

    private static double lerDouble(String msg) {
        while (true) {
            try { return Double.parseDouble(lerTexto(msg).replace(",", ".")); }
            catch (NumberFormatException e) { System.out.println("Digite um número válido."); }
        }
    }

}



// Lembrete: Uma rota nova passa por todas as camadas: 
// SQL no DAO → método na interface → implementação nos dois DAOs → JSON → handler. 
// É o mesmo caminho de qualquer funcionalidade nova num sistema de verdade.