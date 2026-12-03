package br.com.crud.teste;

import java.util.Objects;

// Um "mini JUnit" feito à mão.
// Cada método confere uma coisa. Se estiver errado, lança AssertionError,
// e o RodarTestes conta aquele teste como FALHOU.
public class Verifica {

    // Confere se dois valores são iguais
    public static void igual(Object esperado, Object obtido, String descricao) {
        if (!Objects.equals(esperado, obtido)) {
            throw new AssertionError(descricao
                + "\n        esperado: " + esperado
                + "\n        obtido:   " + obtido);
        }
    }

    // Confere se uma condição é verdadeira
    public static void verdadeiro(boolean condicao, String descricao) {
        if (!condicao) throw new AssertionError(descricao);
    }

    // Confere se um trecho de código LANÇA a exceção esperada.
    // Usado para testar a validação: "criar produto com preço -1 TEM que dar erro".
    public static void lancaExcecao(Class<? extends Throwable> tipoEsperado,
                                    Runnable codigo, String descricao) {
        try {
            codigo.run();
        } catch (Throwable e) {
            if (tipoEsperado.isInstance(e)) return;   // lançou a exceção certa: passou
            throw new AssertionError(descricao + "\n        lançou "
                + e.getClass().getSimpleName() + " em vez de " + tipoEsperado.getSimpleName());
        }
        throw new AssertionError(descricao + "\n        não lançou nenhuma exceção");
    }
}
