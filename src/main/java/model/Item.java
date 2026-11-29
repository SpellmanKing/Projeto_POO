package model;

import exception.DoacaoInvalidaException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;

/**
 * Superclasse ABSTRATA de todo item doado (itens A1, A2, A3, A5).
 *
 * E abstrata porque nao existe "um item generico" na ONG: todo item e
 * perecivel, nao perecivel ou de higiene. Cada tipo calcula a prioridade
 * de um jeito, por isso calcularPrioridade() e getTipo() sao abstratos.
 */
public abstract class Item implements Priorizavel {

    /** STRICT: recusa datas impossiveis como 31/02/2026 em vez de "ajustar". */
    public static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private int id;
    private int doacaoId;
    private String descricao;
    private int quantidade;

    /**
     * SEM SETTER (item A1). A validade e impressa pelo fabricante na
     * embalagem e nao muda depois que o item chega. Se foi digitada
     * errada, a tela cria um NOVO objeto pelo construtor, que valida tudo
     * de novo. Assim nenhum codigo consegue "esticar" a validade de um
     * item ja criado.
     */
    private final LocalDate validade;

    /** Construtor para item NOVO (ainda sem id no banco). */
    protected Item(String descricao, int quantidade, LocalDate validade) throws DoacaoInvalidaException {
        setDescricao(descricao);
        setQuantidade(quantidade);
        this.validade = validade;
    }

    /** Construtor SOBRECARREGADO para item que ja existe no banco. */
    protected Item(int id, int doacaoId, String descricao, int quantidade, LocalDate validade)
            throws DoacaoInvalidaException {
        this(descricao, quantidade, validade);
        setId(id);
        setDoacaoId(doacaoId);
    }

    // ------------------------------------------------------------------
    // Metodos abstratos: cada subclasse e obrigada a implementar
    // ------------------------------------------------------------------

    /** Nome do tipo gravado na coluna item.tipo. */
    public abstract String getTipo();

    // calcularPrioridade() vem da interface Priorizavel e tambem fica
    // abstrato aqui: a classe abstrata nao sabe calcular, so as filhas.

    // ------------------------------------------------------------------
    // Metodos concretos compartilhados por todas as subclasses
    // ------------------------------------------------------------------

    public boolean estaVencido() {
        return validade != null && validade.isBefore(LocalDate.now());
    }

    /** Dias que faltam para vencer (negativo se ja venceu). */
    public long diasParaVencer() {
        if (validade == null) {
            return Long.MAX_VALUE;
        }
        return ChronoUnit.DAYS.between(LocalDate.now(), validade);
    }

    /**
     * REGRA DE NEGOCIO 2: distribuir (dar saida de) parte do item.
     * Nao deixa retirar mais do que existe nem distribuir item vencido.
     * A quantidade pode chegar a zero: o item fica esgotado e o DAO o remove.
     */
    public void retirar(int unidades) throws DoacaoInvalidaException {
        if (unidades <= 0) {
            throw new DoacaoInvalidaException("Informe uma quantidade maior que zero para distribuir.");
        }
        if (estaVencido()) {
            throw new DoacaoInvalidaException("\"" + descricao + "\" esta vencido e nao pode ser distribuido. "
                    + "Use o botao \"Descartar vencidos\".");
        }
        if (unidades > quantidade) {
            throw new DoacaoInvalidaException("So ha " + quantidade + " unidade(s) de \"" + descricao
                    + "\" em estoque (pedido: " + unidades + ").");
        }
        quantidade -= unidades;
    }

    public boolean isEsgotado() {
        return quantidade == 0;
    }

    /** Texto mostrado na coluna "Situacao" da tela. */
    public String getSituacao() {
        if (validade == null) {
            return "Nao vence";
        }
        long dias = diasParaVencer();
        if (dias < 0) {
            return "VENCIDO - descartar";
        }
        if (dias == 0) {
            return "Vence HOJE";
        }
        if (dias <= 3) {
            return "Vence em " + dias + " dia(s)";
        }
        return "OK";
    }

    public String getValidadeFormatada() {
        return validade == null ? "-" : validade.format(FORMATO_DATA);
    }

    // ------------------------------------------------------------------
    // Getters e setters com VALIDACAO (item A1)
    // ------------------------------------------------------------------

    public int getId() {
        return id;
    }

    /** Usado pelo DAO depois do INSERT, quando o banco gera o id. */
    public void setId(int id) throws DoacaoInvalidaException {
        if (id <= 0) {
            throw new DoacaoInvalidaException("Id do item invalido: " + id);
        }
        this.id = id;
    }

    public int getDoacaoId() {
        return doacaoId;
    }

    public void setDoacaoId(int doacaoId) throws DoacaoInvalidaException {
        if (doacaoId <= 0) {
            throw new DoacaoInvalidaException("O item precisa pertencer a uma doacao.");
        }
        this.doacaoId = doacaoId;
    }

    public String getDescricao() {
        return descricao;
    }

    /** Validacao 1: descricao obrigatoria e com no maximo 60 letras (tamanho da coluna). */
    public void setDescricao(String descricao) throws DoacaoInvalidaException {
        if (descricao == null || descricao.isBlank()) {
            throw new DoacaoInvalidaException("Informe a descricao do item.");
        }
        if (descricao.trim().length() > 60) {
            throw new DoacaoInvalidaException("A descricao deve ter no maximo 60 caracteres.");
        }
        this.descricao = descricao.trim();
    }

    public int getQuantidade() {
        return quantidade;
    }

    /** Validacao 2: nao faz sentido doar zero ou quantidade negativa. */
    public void setQuantidade(int quantidade) throws DoacaoInvalidaException {
        if (quantidade <= 0) {
            throw new DoacaoInvalidaException("A quantidade deve ser maior que zero (informado: " + quantidade + ").");
        }
        if (quantidade > 10_000) {
            throw new DoacaoInvalidaException("Quantidade acima do limite de 10.000 unidades por item.");
        }
        this.quantidade = quantidade;
    }

    public LocalDate getValidade() {
        return validade;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s - %d un. - validade %s", getTipo(), descricao, quantidade, getValidadeFormatada());
    }
}
