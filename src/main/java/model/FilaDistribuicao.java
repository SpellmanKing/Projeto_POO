package model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fila de distribuicao: decide o que a ONG entrega primeiro.
 *
 * POLIMORFISMO (item A4): a lista e do tipo List<Item> (a superclasse),
 * mas cada elemento e um Perecivel, NaoPerecivel ou Higiene. Quando o
 * laco chama item.calcularPrioridade(), o Java executa a versao da
 * SUBCLASSE REAL do objeto (ligacao dinamica), sem nenhum if/instanceof.
 */
public class FilaDistribuicao {

    public static final int LIMITE_URGENTE = 70;

    private final List<Item> itens;

    private int totalUnidades;
    private int vencidos;
    private int urgentes;
    private final Map<String, Integer> unidadesPorTipo = new LinkedHashMap<>();

    public FilaDistribuicao(List<Item> itens) {
        this.itens = new ArrayList<>(itens);
        calcularResumo();
    }

    /** O laco polimorfico sobre List<Item>. */
    private void calcularResumo() {
        for (Item item : itens) {
            int prioridade = item.calcularPrioridade(); // qual versao roda? a do objeto real!

            totalUnidades += item.getQuantidade();
            unidadesPorTipo.merge(item.getTipo(), item.getQuantidade(), Integer::sum);
            if (item.estaVencido()) {
                vencidos++;
            } else if (prioridade >= LIMITE_URGENTE) {
                urgentes++;
            }
        }
    }

    /** Itens do mais urgente para o menos urgente; vencidos vao para o fim. */
    public List<Item> getOrdenada() {
        List<Item> ordenada = new ArrayList<>(itens);
        ordenada.sort(Comparator.comparingInt(Item::calcularPrioridade).reversed());
        return ordenada;
    }

    public int getTotalUnidades() {
        return totalUnidades;
    }

    public int getVencidos() {
        return vencidos;
    }

    public int getUrgentes() {
        return urgentes;
    }

    public Map<String, Integer> getUnidadesPorTipo() {
        return unidadesPorTipo;
    }
}
