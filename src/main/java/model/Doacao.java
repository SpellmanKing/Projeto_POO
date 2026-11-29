package model;

import exception.DoacaoInvalidaException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Uma doacao recebida pela ONG.
 *
 * COMPOSICAO (item A7): a Doacao TEM uma lista de Itens. Os itens nao
 * existem sozinhos: no banco, excluir a doacao exclui os itens
 * (ON DELETE CASCADE). Nao e heranca porque um item NAO "e uma" doacao,
 * ele "faz parte de" uma doacao.
 */
public class Doacao {

    private int id;
    private String doador;

    /**
     * SEM SETTER: a data em que a doacao chegou e um fato historico.
     * A regra do item vencido depende dela; se pudesse mudar depois,
     * itens ja aceitos poderiam passar a ser invalidos.
     */
    private final LocalDate dataRecebimento;

    private final List<Item> itens = new ArrayList<>();

    /** Construtor para doacao NOVA. */
    public Doacao(String doador, LocalDate dataRecebimento) throws DoacaoInvalidaException {
        setDoador(doador);
        if (dataRecebimento == null) {
            throw new DoacaoInvalidaException("Informe a data de recebimento.");
        }
        if (dataRecebimento.isAfter(LocalDate.now())) {
            throw new DoacaoInvalidaException("A data de recebimento nao pode ser no futuro.");
        }
        this.dataRecebimento = dataRecebimento;
    }

    /** Construtor SOBRECARREGADO para doacao lida do banco. */
    public Doacao(int id, String doador, LocalDate dataRecebimento) throws DoacaoInvalidaException {
        this(doador, dataRecebimento);
        setId(id);
    }

    /**
     * REGRA DE NEGOCIO principal: a ONG nao aceita item que ja estava
     * vencido quando a doacao chegou. Lanca a excecao personalizada.
     */
    public void validarItem(Item item) throws DoacaoInvalidaException {
        if (item == null) {
            throw new DoacaoInvalidaException("Item nulo.");
        }
        if (item.getValidade() != null && item.getValidade().isBefore(dataRecebimento)) {
            throw new DoacaoInvalidaException(String.format(
                    "O item \"%s\" venceu em %s, antes da doacao chegar (%s). Itens vencidos nao podem ser aceitos.",
                    item.getDescricao(), item.getValidadeFormatada(), dataRecebimento.format(Item.FORMATO_DATA)));
        }
    }

    public void adicionarItem(Item item) throws DoacaoInvalidaException {
        validarItem(item);
        itens.add(item);
    }

    /** Lista so de leitura: ninguem adiciona item sem passar pela regra. */
    public List<Item> getItens() {
        return Collections.unmodifiableList(itens);
    }

    public int getTotalUnidades() {
        int total = 0;
        for (Item item : itens) {
            total += item.getQuantidade();
        }
        return total;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) throws DoacaoInvalidaException {
        if (id <= 0) {
            throw new DoacaoInvalidaException("Id da doacao invalido: " + id);
        }
        this.id = id;
        // os itens da doacao passam a apontar para o id gerado
        for (Item item : itens) {
            item.setDoacaoId(id);
        }
    }

    public String getDoador() {
        return doador;
    }

    public void setDoador(String doador) throws DoacaoInvalidaException {
        if (doador == null || doador.isBlank()) {
            throw new DoacaoInvalidaException("Informe o nome do doador.");
        }
        if (doador.trim().length() > 100) {
            throw new DoacaoInvalidaException("O nome do doador deve ter no maximo 100 caracteres.");
        }
        this.doador = doador.trim();
    }

    public LocalDate getDataRecebimento() {
        return dataRecebimento;
    }

    @Override
    public String toString() {
        return "#" + id + " - " + doador + " (" + dataRecebimento.format(Item.FORMATO_DATA) + ")";
    }
}
