package br.com.crud.web;

import br.com.crud.dao.ProdutoDAO;
import br.com.crud.model.Produto;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

// Recebe TODOS os pedidos que começam com /produtos e decide o que fazer.
// É o equivalente ao "switch (opcao)" do menu do console.
public class ProdutoHandler implements HttpHandler {
    // Tamanho máximo do corpo aceito (4 KB). Um produto em JSON tem ~100 bytes,
    // então 4096 sobra muito. O raw-clang-crud usa o mesmo limite (MAX_BODY_LEN).
    private static final int LIMITE_CORPO = 4096;

    private final ProdutoDAO dao;

    public ProdutoHandler(ProdutoDAO dao) {
        this.dao = dao;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String metodo = ex.getRequestMethod();           // GET, POST, PUT, DELETE
        String caminho = ex.getRequestURI().getPath();   // ex.: /produtos/3
        System.out.println("[" + Thread.currentThread().getName() + "] " + metodo + " " + ex.getRequestURI());

        try {
            // "/produtos/3" -> ["", "produtos", "3"]
            String[] partes = caminho.split("/");

            if (partes.length == 2) {                    // /produtos
                switch (metodo) {
                    case "GET"  -> listar(ex);
                    case "POST" -> criar(ex);
                    default     -> responder(ex, 405, Json.erro("Método não permitido."));
                }
            
            // O roteador é lido de cima pra baixo, e o primeiro caso que bate ganha.
            // Por isso o específico (/total) vem antes do genérico (/{id}).
            } else if (partes.length == 3 && partes[2].equals("total")) { // /produtos/total
                if (metodo.equals("GET")) totalItens(ex);
                else responder(ex, 405, Json.erro("Método não permitido."));
            } else if (partes.length == 3) {             // /produtos/{id}
                int id = lerId(partes[2]);
                switch (metodo) {
                    case "GET"    -> buscar(ex, id);
                    case "PUT"    -> atualizar(ex, id);
                    case "DELETE" -> remover(ex, id);
                    default       -> responder(ex, 405, Json.erro("Método não permitido."));
                }
            } else {
                responder(ex, 404, Json.erro("Rota não encontrada."));
            }

        } catch (CorpoGrandeDemaisException e) {
            // 413 = Payload Too Large ("o que você mandou é grande demais")
            responder(ex, 413, Json.erro(e.getMessage()));
        } catch (IllegalArgumentException e) {
            // Dados inválidos (validação do Produto, JSON mal formado, id inválido)
            responder(ex, 400, Json.erro(e.getMessage()));
        } catch (RuntimeException e) {
            // Qualquer outra coisa (ex.: erro no banco) é culpa do servidor
            e.printStackTrace();
            responder(ex, 500, Json.erro("Erro interno no servidor."));
        } catch (Error e) {
            // Rede de segurança: StackOverflowError, OutOfMemoryError...
            // Não são Exception, então os catch acima não pegam. Sem este catch,
            // o cliente nunca recebe resposta e fica esperando para sempre.
            e.printStackTrace();
            try {
                responder(ex, 500, Json.erro("Erro interno no servidor."));
            } catch (Throwable ignorado) {
                ex.close();   // se nem responder der, pelo menos fecha a conexão
            }
        }
    }

    // GET /produtos   e   GET /produtos?nome=ca
    private void listar(HttpExchange ex) throws IOException {
        String nome = lerParametro(ex, "nome");
        var lista = (nome == null) ? dao.listarTodos() : dao.buscarPorNome(nome);
        responder(ex, 200, Json.lista(lista));
    }

    // POST /produtos
    private void criar(HttpExchange ex) throws IOException {
        Produto p = Json.lerProduto(lerCorpo(ex));
        dao.salvar(p);
        responder(ex, 201, Json.produto(p));   // 201 = Created
    }

    // GET /produtos/{id}
    private void buscar(HttpExchange ex, int id) throws IOException {
        Optional<Produto> p = dao.buscarPorId(id);
        if (p.isPresent()) responder(ex, 200, Json.produto(p.get()));
        else responder(ex, 404, Json.erro("Produto não encontrado."));
    }

    // GET /produtos/total
    private void totalItens(HttpExchange ex) throws IOException {
        int totalItens = dao.totalItens();
        responder(ex, 200, Json.totalItens(totalItens));
    }

    // PUT /produtos/{id}
    private void atualizar(HttpExchange ex, int id) throws IOException {
        Produto p = Json.lerProduto(lerCorpo(ex));
        p.setId(id);
        if (dao.atualizar(p)) responder(ex, 200, Json.produto(p));
        else responder(ex, 404, Json.erro("Produto não encontrado."));
    }

    // DELETE /produtos/{id}
    private void remover(HttpExchange ex, int id) throws IOException {
        if (dao.remover(id)) responder(ex, 204, null);   // 204 = deu certo, sem corpo
        else responder(ex, 404, Json.erro("Produto não encontrado."));
    }

    // ---------- Auxiliares ----------

    private int lerId(String texto) {
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("ID inválido: " + texto);
        }
    }

    // Lê no MÁXIMO LIMITE_CORPO + 1 bytes. Se vier aquele 1 byte a mais,
    // o corpo passou do limite. Assim o servidor nunca carrega na memória
    // mais que 4 KB por pedido, não importa o tamanho do que o cliente mandar.
    private String lerCorpo(HttpExchange ex) throws IOException {
        byte[] bytes = ex.getRequestBody().readNBytes(LIMITE_CORPO + 1);
        if (bytes.length > LIMITE_CORPO) {
            throw new CorpoGrandeDemaisException(LIMITE_CORPO);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    // Pega um parâmetro da URL, ex.: /produtos?nome=ca  ->  "ca"
    private String lerParametro(HttpExchange ex, String nome) {
        String query = ex.getRequestURI().getRawQuery();
        if (query == null) return null;
        for (String par : query.split("&")) {
            String[] kv = par.split("=", 2);
            if (kv[0].equals(nome) && kv.length == 2)
                return URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
        }
        return null;
    }

    private void responder(HttpExchange ex, int status, String corpo) throws IOException {
        if (corpo == null) {
            ex.sendResponseHeaders(status, -1);  // -1 = sem corpo
            ex.close();
            return;
        }
        byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }
}
