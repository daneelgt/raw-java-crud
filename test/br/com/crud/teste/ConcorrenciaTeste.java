package br.com.crud.teste;

import br.com.crud.dao.ProdutoDAO;
import br.com.crud.model.Produto;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

// Testa o DAO com VÁRIAS threads mexendo nele AO MESMO TEMPO,
// do jeito que acontece no servidor com a thread pool.
public class ConcorrenciaTeste {
    private static final int THREADS = 10;
    private static final int PRODUTOS_POR_THREAD = 50;

    public static void registrar(RodarTestes r, String nomeDAO, Supplier<ProdutoDAO> fabrica) {
        String p = "[" + nomeDAO + "] ";

        r.teste(p + THREADS + " threads salvando ao mesmo tempo não perdem nada", () -> {
            ProdutoDAO dao = fabrica.get();
            AtomicInteger erros = new AtomicInteger();

            // O "portão de largada": todas as threads esperam aqui
            // e saem JUNTAS, para aumentar a chance de colisão.
            CountDownLatch largada = new CountDownLatch(1);

            ExecutorService equipe = Executors.newFixedThreadPool(THREADS);
            for (int t = 0; t < THREADS; t++) {
                int numeroThread = t;
                equipe.submit(() -> {
                    try {
                        largada.await();
                        for (int i = 0; i < PRODUTOS_POR_THREAD; i++) {
                            dao.salvar(new Produto("T" + numeroThread + "-P" + i, 1, 1));
                        }
                    } catch (Exception e) {
                        erros.incrementAndGet();
                        System.out.println("        thread " + numeroThread + " deu erro: " + e.getCause());
                    }
                });
            }

            largada.countDown();                       // VAI!
            equipe.shutdown();                         // não aceita mais tarefas
            try {
                equipe.awaitTermination(60, TimeUnit.SECONDS); // espera todas terminarem
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }

            List<Produto> todos = dao.listarTodos();
            Set<Integer> idsUnicos = new HashSet<>();
            for (Produto produto : todos) idsUnicos.add(produto.getId());

            int esperado = THREADS * PRODUTOS_POR_THREAD;
            Verifica.igual(0, erros.get(), "threads que deram erro");
            Verifica.igual(esperado, todos.size(), "produtos salvos");
            Verifica.igual(esperado, idsUnicos.size(), "ids diferentes (sem repetidos)");
        });
    }
}
