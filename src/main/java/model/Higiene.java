package model;

import exception.DoacaoInvalidaException;

/**
 * Higiene "e um" Item (heranca, item A3): sabonete, pasta de dente...
 * Nao tem validade, entao a validade e sempre null.
 */
public class Higiene extends Item {

    public static final String TIPO = "HIGIENE";

    public Higiene(String descricao, int quantidade) throws DoacaoInvalidaException {
        super(descricao, quantidade, null);
    }

    public Higiene(int id, int doacaoId, String descricao, int quantidade) throws DoacaoInvalidaException {
        super(id, doacaoId, descricao, quantidade, null);
    }

    /** Regra: nunca estraga, prioridade fixa e baixa. */
    @Override
    public int calcularPrioridade() {
        return 5;
    }

    @Override
    public String getTipo() {
        return TIPO;
    }
}
