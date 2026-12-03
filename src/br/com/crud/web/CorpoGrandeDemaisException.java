package br.com.crud.web;

// Lançada quando o cliente manda um corpo maior que o limite.
// É uma exceção própria (e não IllegalArgumentException) porque
// precisa virar um código HTTP diferente: 413 em vez de 400.
public class CorpoGrandeDemaisException extends RuntimeException {
    public CorpoGrandeDemaisException(int limite) {
        super("Corpo do pedido maior que o limite de " + limite + " bytes.");
    }
}
