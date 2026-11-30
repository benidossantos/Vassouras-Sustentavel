package br.vassouras.sustentavel.seguranca;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Limitador simples em memória (janela deslizante) para rotas sensíveis como login e cadastro. */
@Component
public class LimitadorTaxa {
    private final Map<String, Deque<Instant>> eventos = new ConcurrentHashMap<>();

    public boolean permitir(String chave, int maximo, Duration janela) {
        Instant agora = Instant.now();
        Deque<Instant> fila = eventos.computeIfAbsent(chave, k -> new ArrayDeque<>());
        synchronized (fila) {
            while (!fila.isEmpty() && fila.peekFirst().isBefore(agora.minus(janela))) fila.pollFirst();
            if (fila.size() >= maximo) return false;
            fila.addLast(agora);
            return true;
        }
    }

    public void limpar() {
        eventos.clear();
    }
}
