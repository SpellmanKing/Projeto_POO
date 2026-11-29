package view;

import dao.ItemDAO;
import exception.DoacaoInvalidaException;
import exception.PersistenciaException;
import model.FilaDistribuicao;
import model.Item;
import model.LinhaEstoque;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.FlowLayout;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Aba "Fila de distribuicao": mostra os itens do mais urgente para o
 * menos urgente. A ordem vem do calcularPrioridade() de cada subclasse.
 */
public class PainelFila extends JPanel implements Recarregavel {

    private static final Color FUNDO_VENCIDO = new Color(0xECEFF1);
    private static final Color FUNDO_URGENTE = new Color(0xFFEBEE);
    private static final Color FUNDO_ATENCAO = new Color(0xFFF3E0);

    private final ItemDAO itemDAO = new ItemDAO();
    private final JLabel lblResumo = new JLabel(" ");

    private final DefaultTableModel modeloTabela = new DefaultTableModel(
            new Object[]{"#", "Prioridade", "Tipo", "Descrição", "Qtd", "Validade", "Situação", "Doador"}, 0) {
        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable tabela = new JTable(modeloTabela);
    private List<Item> ordenada = new ArrayList<>();
    private FilaDistribuicao fila;
    private final JTextField txtQuantidade = new JTextField(5);

    public PainelFila() {
        super(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(16, 22, 18, 22));

        // Topo do cartao: resumo + legenda de cores + botao atualizar
        lblResumo.setFont(lblResumo.getFont().deriveFont(Font.BOLD));
        lblResumo.setForeground(Tema.TEXTO);
        JPanel legenda = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        legenda.add(Tema.etiqueta("Distribuir já (≥ " + FilaDistribuicao.LIMITE_URGENTE + ")", FUNDO_URGENTE, Tema.VERMELHO));
        legenda.add(Tema.etiqueta("Atenção (≥ 40)", FUNDO_ATENCAO, Tema.LARANJA));
        legenda.add(Tema.etiqueta("Vencido: descartar", FUNDO_VENCIDO, Color.GRAY));
        JPanel textos = new JPanel(new BorderLayout(0, 8));
        textos.add(lblResumo, BorderLayout.NORTH);
        textos.add(legenda, BorderLayout.SOUTH);
        JPanel topo = new JPanel(new BorderLayout());
        topo.add(textos, BorderLayout.CENTER);
        JButton btnAtualizar = Tema.botao("Atualizar fila");
        btnAtualizar.addActionListener(e -> recarregar());
        JPanel envolve = new JPanel(new BorderLayout());
        envolve.add(btnAtualizar, BorderLayout.NORTH);
        topo.add(envolve, BorderLayout.EAST);

        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Tema.estilizarTabela(tabela);
        tabela.setDefaultRenderer(Object.class, new CorPorPrioridade()); // depois do estilo padrao
        tabela.getColumnModel().getColumn(1).setCellRenderer(new Celulas.BarraPrioridade());
        tabela.getColumnModel().getColumn(6).setCellRenderer(new Celulas.EtiquetaSituacao());
        Tema.larguras(tabela, 45, 150, 130, 200, 60, 110, 180, 210);
        tabela.getColumnModel().getColumn(0).setMaxWidth(55);

        JPanel conteudo = new JPanel(new BorderLayout(0, 12));
        conteudo.add(topo, BorderLayout.NORTH);
        conteudo.add(Tema.rolagem(tabela), BorderLayout.CENTER);
        add(Tema.secao("Itens por ordem de prioridade", conteudo), BorderLayout.CENTER);

        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        acoes.add(new JLabel("Quantidade a entregar do item selecionado"));
        txtQuantidade.putClientProperty("JTextField.placeholderText", "0");
        acoes.add(txtQuantidade);
        JButton btnDistribuir = Tema.botaoPrimario("Distribuir");
        btnDistribuir.addActionListener(e -> distribuir());
        txtQuantidade.addActionListener(e -> distribuir()); // Enter no campo tambem distribui
        acoes.add(btnDistribuir);
        acoes.add(new JLabel("        "));
        JButton btnDescartar = Tema.botaoPerigo("Descartar vencidos");
        btnDescartar.addActionListener(e -> descartarVencidos());
        acoes.add(btnDescartar);
        add(Tema.secao("Saída de estoque", acoes), BorderLayout.SOUTH);
    }

    /** Caminho: tela -> Item.retirar() (regra) -> ItemDAO.registrarDistribuicao() (UPDATE ou DELETE). */
    private void distribuir() {
        int linha = tabela.getSelectedRow();
        if (linha < 0) {
            Mensagens.aviso(this, "Selecione na fila o item que será entregue.");
            return;
        }
        Item item = ordenada.get(linha);
        int unidades;
        try {
            unidades = Integer.parseInt(txtQuantidade.getText().trim());
        } catch (NumberFormatException ex) {
            Mensagens.aviso(this, "Digite a quantidade a entregar (número inteiro).");
            return;
        }
        try {
            item.retirar(unidades);
            itemDAO.registrarDistribuicao(item);
            Mensagens.sucesso(this, item.isEsgotado()
                    ? "\"" + item.getDescricao() + "\" foi totalmente distribuído e saiu do estoque."
                    : unidades + " unidade(s) de \"" + item.getDescricao() + "\" entregue(s). Restam " + item.getQuantidade() + ".");
            txtQuantidade.setText("");
        } catch (DoacaoInvalidaException ex) {
            Mensagens.regra(this, ex);
        } catch (PersistenciaException ex) {
            Mensagens.banco(this, ex);
        }
        recarregar(); // relê do banco: a tela sempre mostra o que esta gravado
    }

    private void descartarVencidos() {
        if (fila == null || fila.getVencidos() == 0) {
            Mensagens.aviso(this, "Não há itens vencidos no estoque.");
            return;
        }
        if (!Mensagens.confirmar(this, "Descartar " + fila.getVencidos() + " item(ns) vencido(s)?\nEles serão excluídos do banco.")) {
            return;
        }
        try {
            int removidos = itemDAO.excluirVencidos();
            Mensagens.sucesso(this, removidos + " item(ns) vencido(s) descartado(s).");
        } catch (PersistenciaException ex) {
            Mensagens.banco(this, ex);
        }
        recarregar();
    }

    @Override
    public void recarregar() {
        List<LinhaEstoque> linhas;
        try {
            linhas = itemDAO.listarEstoque();
        } catch (PersistenciaException ex) {
            Mensagens.banco(this, ex);
            return;
        }

        List<Item> itens = new ArrayList<>();
        Map<Integer, String> doadorPorItem = new HashMap<>();
        for (LinhaEstoque l : linhas) {
            itens.add(l.item());
            doadorPorItem.put(l.item().getId(), l.doador());
        }

        fila = new FilaDistribuicao(itens);
        ordenada = fila.getOrdenada();

        modeloTabela.setRowCount(0);
        int posicao = 1;
        for (Item item : ordenada) {
            modeloTabela.addRow(new Object[]{
                    posicao++, item.calcularPrioridade(), Tema.nomeTipo(item.getTipo()), item.getDescricao(),
                    item.getQuantidade(), item.getValidadeFormatada(), item.getSituacao(),
                    doadorPorItem.get(item.getId())});
        }

        lblResumo.setText(String.format(
                "%d unidades em estoque   •   %d item(ns) para distribuir já   •   %d vencido(s) para descartar",
                fila.getTotalUnidades(), fila.getUrgentes(), fila.getVencidos()));
    }

    /**
     * Celulas comuns da fila: posicao em negrito e texto cinza para vencidos.
     * (A prioridade e a situacao tem celulas proprias, em Celulas.)
     */
    private class CorPorPrioridade extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor, boolean selecionada,
                                                       boolean foco, int linha, int coluna) {
            Component c = super.getTableCellRendererComponent(tabela, valor, selecionada, foco, linha, coluna);
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            setHorizontalAlignment(valor instanceof Number ? CENTER : LEFT);
            if (linha >= ordenada.size()) {
                return c;
            }
            Item item = ordenada.get(tabela.convertRowIndexToModel(linha));
            if (!selecionada) {
                c.setBackground(linha % 2 == 0 ? tabela.getBackground() : new Color(0xFAFBFA));
                c.setForeground(item.estaVencido() ? Color.GRAY : Tema.TEXTO);
            }
            c.setFont(coluna == 0 ? c.getFont().deriveFont(Font.BOLD) : c.getFont());
            return c;
        }
    }
}
