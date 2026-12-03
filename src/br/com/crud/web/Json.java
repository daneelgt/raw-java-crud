package br.com.crud.web;

import br.com.crud.model.Produto;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Conversão Produto <-> JSON feita à mão, sem biblioteca.
// É simples de propósito: só entende objetos "planos" como
//   {"nome": "Caneta", "preco": 2.5, "quantidadeItens": 10}
public class Json {

    // ---------- Java -> JSON ----------

    public static String produto(Produto p) {
        return String.format(java.util.Locale.US,
            "{\"id\":%d,\"nome\":\"%s\",\"preco\":%.2f,\"quantidadeItens\":%d}",
            p.getId(), escapar(p.getNome()), p.getPreco(), p.getQuantidadeItens());
    }

    public static String lista(List<Produto> produtos) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < produtos.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(produto(produtos.get(i)));
        }
        return sb.append("]").toString();
    }

    public static String totalItens(int total) {
        return "{\"totalItens\":" + total + "}";
    }

    public static String erro(String mensagem) {
        return "{\"erro\":\"" + escapar(mensagem) + "\"}";
    }

    // Aspas e barras dentro de um texto precisam de "\" na frente no JSON
    private static String escapar(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    // ---------- JSON -> Java ----------

    // Lê o produto enviado pelo cliente. Campo faltando ou inválido vira
    // IllegalArgumentException, a mesma exceção que o Produto já usa.
    public static Produto lerProduto(String json) {
        String nome = lerTexto(json, "nome");
        double preco = Double.parseDouble(lerNumero(json, "preco"));
        int quantidade;
        try {
            quantidade = Integer.parseInt(lerNumero(json, "quantidadeItens"));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Campo 'quantidadeItens' deve ser um número inteiro.");
        }
        return new Produto(nome, preco, quantidade); // o construtor valida
    }

    private static String lerTexto(String json, String campo) {
        // procura por:  "campo" : "valor"
        Matcher m = Pattern
            // Forma "desenrolada": [^"\\]* pega o texto comum de uma vez só, sem recursão.
            // A forma antiga, ((?:[^"\\]|\\.)*), estourava a pilha (StackOverflowError)
            // com textos de umas 2 mil letras.
            .compile("\"" + campo + "\"\\s*:\\s*\"([^\"\\\\]*(?:\\\\.[^\"\\\\]*)*)\"")
            .matcher(json);
        if (!m.find())
            throw new IllegalArgumentException("Campo '" + campo + "' (texto) é obrigatório.");
        return m.group(1).replace("\\\"", "\"").replace("\\\\", "\\");
    }

    private static String lerNumero(String json, String campo) {
        // procura por:  "campo" : 123   ou   "campo" : 12.5
        Matcher m = Pattern
            .compile("\"" + campo + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)")
            .matcher(json);
        if (!m.find())
            throw new IllegalArgumentException("Campo '" + campo + "' (número) é obrigatório.");
        return m.group(1);
    }
}
