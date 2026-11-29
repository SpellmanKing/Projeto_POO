package model;

import exception.DoacaoInvalidaException;

import java.time.LocalDate;

/**
 * NaoPerecivel "e um" Item (heranca, item A3): arroz, feijao, leite UHT...
 * Dura meses, entao a prioridade cresce devagar.
 */
public class NaoPerecivel extends Item {

    public static final String TIPO = "NAO_PERECIVEL";

    public NaoPerecivel(String descricao, int quantidade, LocalDate validade) throws DoacaoInvalidaException {
        super(descricao, quantidade, exigirValidade(validade));
    }

    public NaoPerecivel(int id, int doacaoId, String descricao, int quantidade, LocalDate validade)
            throws DoacaoInvalidaException {
        super(id, doacaoId, descricao, quantidade, exigirValidade(validade));
    }

    private static LocalDate exigirValidade(LocalDate validade) throws DoacaoInvalidaException {
        if (validade == null) {
            throw new DoacaoInvalidaException("Item nao perecivel tambem precisa ter validade (veja a embalagem).");
        }
        return validade;
    }

    /**
     * Regra: no maximo 70 pontos, perdendo 1 ponto por semana que falta
     * para vencer (minimo 5). Vencido = 0.
     */
    @Override
    public int calcularPrioridade() {
        if (estaVencido()) {
            return 0;
        }
        long pontos = 70 - diasParaVencer() / 7;
        return (int) Math.max(5, pontos);
    }

    @Override
    public String getTipo() {
        return TIPO;
    }
}
