package view;

import dao.DoacaoDAO;
import dao.ItemDAO;
import exception.DoacaoInvalidaException;
import exception.PersistenciaException;
import model.Doacao;
import model.Item;
import model.LinhaEstoque;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Aba "Estoque": lista os itens com o doador (consulta com JOIN) e permite
 * incluir item em uma doacao existente, alterar e excluir itens.
 */
public class PainelEstoque extends JPanel implements Recarregavel {

    private final ItemDAO itemDAO = new ItemDAO();
    private final DoacaoDAO doacaoDAO = new DoacaoDAO();

    private final JComboBox<Doacao> cmbDoacao = new JComboBox<>();
    private final FormularioItem formItem = new FormularioItem();
    private final JTextField txtFiltro = new JTextField(20);

    private final DefaultTableModel modeloTabela = new DefaultTableModel(
            new Object[]{"ID", "Tipo", "Descrição", "Qtd", "Validade", "Situação", "Doação", "Doador"}, 0) {
        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int coluna) {
            return coluna == 0 || coluna == 3 || coluna == 6 ? Integer.class : String.class;
        }
    };
    private final JTable tabela = new JTable(modeloTabela);
    private final TableRowSorter<DefaultTableModel> ordenador = new TableRowSorter<>(modeloTabela);
    private List<LinhaEstoque> linhas = new ArrayList<>();

    public PainelEstoque() {
        super(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(16, 22, 18, 22));
        add(montarFormulario(), BorderLayout.NORTH);
        add(montarTabela(), BorderLayout.CENTER);
    }

    private JPanel montarFormulario() {
        JPanel painel = new JPanel(new BorderLayout(0, 8));

        JPanel linhaDoacao = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        linhaDoacao.add(new JLabel("Doação"));
        linhaDoacao.add(cmbDoacao);
        painel.add(linhaDoacao, BorderLayout.NORTH);
        painel.add(formItem, BorderLayout.CENTER);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton btnIncluir = Tema.botaoPrimario("+  Incluir na doação");
        JButton btnAlterar = Tema.botao("Salvar alteração");
        JButton btnExcluir = Tema.botaoPerigo("Excluir item");
        JButton btnLimpar = Tema.botao("Limpar");
        btnIncluir.addActionListener(e -> incluir());
        btnAlterar.addActionListener(e -> alterar());
        btnExcluir.addActionListener(e -> excluir());
        btnLimpar.addActionListener(e -> limpar());
        botoes.add(btnIncluir);
        botoes.add(btnAlterar);
        botoes.add(btnLimpar);
        botoes.add(new JLabel("   "));
        botoes.add(btnExcluir);
        painel.add(botoes, BorderLayout.SOUTH);

        txtFiltro.putClientProperty("JTextField.placeholderText", "Buscar por descrição, tipo ou doador...");
        txtFiltro.putClientProperty("JTextField.showClearButton", true);

        txtFiltro.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filtrar();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filtrar();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filtrar();
            }
        });
        return Tema.secao("Item do estoque", painel);
    }

    private JPanel montarTabela() {
        tabela.setRowSorter(ordenador);
        Tema.estilizarTabela(tabela);
        Tema.larguras(tabela, 55, 130, 210, 60, 110, 190, 80, 210);
        tabela.getColumnModel().getColumn(5).setCellRenderer(new Celulas.EtiquetaSituacao());
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarSelecionado();
            }
        });
        JPanel topo = new JPanel(new BorderLayout(10, 0));
        topo.add(Tema.textoSuave("Itens com o doador de cada um (consulta com JOIN)"),
                BorderLayout.CENTER);
        txtFiltro.setColumns(26);
        topo.add(txtFiltro, BorderLayout.EAST);

        JPanel conteudo = new JPanel(new BorderLayout(0, 8));
        conteudo.add(topo, BorderLayout.NORTH);
        conteudo.add(Tema.rolagem(tabela), BorderLayout.CENTER);
        return Tema.secao("Itens guardados", conteudo);
    }

    private void incluir() {
        Doacao escolhida = (Doacao) cmbDoacao.getSelectedItem();
        if (escolhida == null) {
            Mensagens.aviso(this, "Cadastre uma doação primeiro (aba Doações).");
            return;
        }
        try {
            Item item = formItem.criarItem();
            Doacao doacao = doacaoDAO.buscarPorId(escolhida.getId()); // dados atualizados do banco
            doacao.adicionarItem(item); // regra do item vencido
            item.setDoacaoId(doacao.getId());
            itemDAO.salvar(item);
            limpar();
            recarregar();
        } catch (DoacaoInvalidaException ex) {
            Mensagens.regra(this, ex);
        } catch (PersistenciaException ex) {
            Mensagens.banco(this, ex);
        }
    }

    /** Cria um NOVO objeto com os dados da tela e o mesmo id (a validade nao tem setter). */
    private void alterar() {
        LinhaEstoque selecionada = linhaSelecionada();
        if (selecionada == null) {
            Mensagens.aviso(this, "Selecione um item na tabela.");
            return;
        }
        try {
            Item atual = selecionada.item();
            Item alterado = formItem.criarItem();
            alterado.setId(atual.getId());
            alterado.setDoacaoId(atual.getDoacaoId());
            Doacao doacao = doacaoDAO.buscarPorId(atual.getDoacaoId());
            doacao.validarItem(alterado);
            itemDAO.atualizar(alterado);
            limpar();
            recarregar();
        } catch (DoacaoInvalidaException ex) {
            Mensagens.regra(this, ex);
        } catch (PersistenciaException ex) {
            Mensagens.banco(this, ex);
        }
    }

    private void excluir() {
        LinhaEstoque selecionada = linhaSelecionada();
        if (selecionada == null) {
            Mensagens.aviso(this, "Selecione um item na tabela.");
            return;
        }
        if (!Mensagens.confirmar(this, "Excluir o item \"" + selecionada.item().getDescricao() + "\"?")) {
            return;
        }
        try {
            itemDAO.excluir(selecionada.item().getId());
            limpar();
            recarregar();
        } catch (PersistenciaException ex) {
            Mensagens.banco(this, ex);
        }
    }

    private LinhaEstoque linhaSelecionada() {
        int linhaVisivel = tabela.getSelectedRow();
        if (linhaVisivel < 0) {
            return null;
        }
        return linhas.get(tabela.convertRowIndexToModel(linhaVisivel));
    }

    private void mostrarSelecionado() {
        LinhaEstoque linha = linhaSelecionada();
        if (linha == null) {
            return;
        }
        formItem.preencher(linha.item());
        for (int i = 0; i < cmbDoacao.getItemCount(); i++) {
            if (cmbDoacao.getItemAt(i).getId() == linha.item().getDoacaoId()) {
                cmbDoacao.setSelectedIndex(i);
                break;
            }
        }
    }

    private void filtrar() {
        String texto = txtFiltro.getText().trim();
        ordenador.setRowFilter(texto.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(texto)));
    }

    private void limpar() {
        tabela.clearSelection();
        formItem.limpar();
    }

    @Override
    public void recarregar() {
        tabela.clearSelection();
        try {
            List<Doacao> doacoes = doacaoDAO.listar();
            linhas = itemDAO.listarEstoque();

            Object escolhida = cmbDoacao.getSelectedItem();
            cmbDoacao.setModel(new DefaultComboBoxModel<>(doacoes.toArray(new Doacao[0])));
            if (escolhida instanceof Doacao anterior) {
                for (Doacao d : doacoes) {
                    if (d.getId() == anterior.getId()) {
                        cmbDoacao.setSelectedItem(d);
                    }
                }
            }
        } catch (PersistenciaException ex) {
            Mensagens.banco(this, ex);
            return;
        }
        modeloTabela.setRowCount(0);
        for (LinhaEstoque l : linhas) {
            Item item = l.item();
            modeloTabela.addRow(new Object[]{
                    item.getId(), Tema.nomeTipo(item.getTipo()), item.getDescricao(), item.getQuantidade(),
                    item.getValidadeFormatada(), item.getSituacao(), item.getDoacaoId(), l.doador()});
        }
    }
}
