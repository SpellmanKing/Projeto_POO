package model;

import exception.DoacaoInvalidaException;

import java.time.LocalDate;

/**
 * Perecivel "e um" Item (heranca, item A3): leite, pao, iogurte...
 * Vence rapido, entao a prioridade sobe muito conforme a validade chega.
 */
public class Perecivel extends Item {

    public static final String TIPO = "PERECIVEL";

    private final boolean refrigerado;

    public Perecivel(String descricao, int quantidade, LocalDate validade, boolean refrigerado)
            throws DoacaoInvalidaException {
        super(descricao, quantidade, exigirValidade(validade));
        this.refrigerado = refrigerado;
    }

    public Perecivel(int id, int doacaoId, String descricao, int quantidade, LocalDate validade, boolean refrigerado)
            throws DoacaoInvalidaException {
        super(id, doacaoId, descricao, quantidade, exigirValidade(validade));
        this.refrigerado = refrigerado;
    }

    /** Todo perecivel precisa ter validade. Roda ANTES do super(...) terminar. */
    private static LocalDate exigirValidade(LocalDate validade) throws DoacaoInvalidaException {
        if (validade == null) {
            throw new DoacaoInvalidaException("Item perecivel precisa ter data de validade.");
        }
        return validade;
    }

    /**
     * Regra: comeca em 100 e perde 5 pontos por dia que falta para vencer
     * (minimo 10). Item refrigerado ganha +10, porque ocupa a geladeira
     * da ONG. Vencido = 0 (nao se distribui, descarta-se).
     */
    @Override
    public int calcularPrioridade() {
        if (estaVencido()) {
            return 0;
        }
        long pontos = Math.max(10, PRIORIDADE_MAXIMA - diasParaVencer() * 5);
        if (refrigerado) {
            pontos += 10;
        }
        return (int) Math.min(pontos, PRIORIDADE_MAXIMA);
    }

    @Override
    public String getTipo() {
        return TIPO;
    }

    public boolean isRefrigerado() {
        return refrigerado;
    }

    @Override
    public String toString() {
        return super.toString() + (refrigerado ? " (refrigerado)" : "");
    }
}
