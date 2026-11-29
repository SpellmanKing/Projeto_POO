package view;

import dao.DoacaoDAO;
import exception.DoacaoInvalidaException;
import exception.PersistenciaException;
import model.Doacao;
import model.Item;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Aba "Doacoes": cadastra uma doacao com varios itens (gravados em uma
 * unica transacao), altera o doador, exclui e lista as doacoes.
 */
public class PainelDoacoes extends JPanel implements Recarregavel {

    private final DoacaoDAO doacaoDAO = new DoacaoDAO();

    private final JTextField txtDoador = new JTextField(25);
    private final JTextField txtData = new JTextField(9);
    private final FormularioItem formItem = new FormularioItem();

    /** Itens digitados que ainda nao foram para o banco (rascunho). */
    private final DefaultListModel<Item> rascunho = new DefaultListModel<>();
    private final JList<Item> lstRascunho = new JList<>(rascunho);

    private final DefaultTableModel modeloTabela = new DefaultTableModel(
            new Object[]{"ID", "Doador", "Recebida em", "Itens", "Unidades"}, 0) {
        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable tabela = new JTable(modeloTabela);
    private List<Doacao> doacoes = new ArrayList<>();

    public PainelDoacoes() {
        super(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(16, 22, 18, 22));
        add(montarFormulario(), BorderLayout.NORTH);
        add(montarTabela(), BorderLayout.CENTER);
        limparFormulario();
    }

    private JPanel montarFormulario() {
        JPanel painel = new JPanel(new BorderLayout(0, 10));

        JPanel linhaDoacao = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        linhaDoacao.add(new JLabel("Doador"));
        linhaDoacao.add(txtDoador);
        linhaDoacao.add(new JLabel("    Recebida em"));
        linhaDoacao.add(txtData);
        txtDoador.putClientProperty("JTextField.placeholderText", "Ex.: Supermercado Central");
        txtData.setToolTipText("A data de recebimento não pode ser alterada depois de salva.");
        painel.add(linhaDoacao, BorderLayout.NORTH);

        // Formulario do item ocupa a linha inteira; botoes ficam ao lado da lista
        JPanel blocoItens = new JPanel(new BorderLayout(10, 6));
        blocoItens.add(formItem, BorderLayout.NORTH);

        lstRascunho.setFixedCellHeight(26);
        JScrollPane rolagem = Tema.rolagem(lstRascunho);
        rolagem.setPreferredSize(new Dimension(400, 72));
        blocoItens.add(rolagem, BorderLayout.CENTER);

        JButton btnAdicionarItem = Tema.botao("+  Adicionar item");
        btnAdicionarItem.addActionListener(e -> adicionarItemAoRascunho());
        JButton btnRemoverItem = Tema.botao("Remover item");
        btnRemoverItem.addActionListener(e -> removerItemDoRascunho());
        JPanel colunaBotoes = new JPanel(new GridLayout(2, 1, 0, 6));
        colunaBotoes.add(btnAdicionarItem);
        colunaBotoes.add(btnRemoverItem);
        JPanel envolve = new JPanel(new BorderLayout());
        envolve.add(colunaBotoes, BorderLayout.NORTH);
        blocoItens.add(envolve, BorderLayout.EAST);

        lstRascunho.setToolTipText("Itens desta doação: todos são gravados juntos, em uma única transação");
        painel.add(blocoItens, BorderLayout.CENTER);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton btnSalvar = Tema.botaoPrimario("Salvar doação");
        JButton btnAlterar = Tema.botao("Alterar doador");
        JButton btnExcluir = Tema.botaoPerigo("Excluir doação");
        JButton btnLimpar = Tema.botao("Limpar / nova doação");
        btnSalvar.addActionListener(e -> salvar());
        btnAlterar.addActionListener(e -> alterarDoador());
        btnExcluir.addActionListener(e -> excluir());
        btnLimpar.addActionListener(e -> limparFormulario());
        botoes.add(btnSalvar);
        botoes.add(btnAlterar);
        botoes.add(btnLimpar);
        botoes.add(new JLabel("   "));
        botoes.add(btnExcluir);
        painel.add(botoes, BorderLayout.SOUTH);
        return Tema.secao("Cadastro de doação", painel);
    }

    /** Usado ao fechar a janela: ha itens digitados que nao foram salvos? */
    public boolean temItensNaoSalvos() {
        return tabela.getSelectedRow() < 0 && !rascunho.isEmpty();
    }

    private JPanel montarTabela() {
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Tema.estilizarTabela(tabela);
        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarSelecionada();
            }
        });
        JPanel conteudo = new JPanel(new BorderLayout(0, 8));
        conteudo.add(Tema.textoSuave("Selecione uma doação para ver seus itens, alterar o doador ou excluir."), BorderLayout.NORTH);
        conteudo.add(Tema.rolagem(tabela), BorderLayout.CENTER);
        return Tema.secao("Doações cadastradas", conteudo);
    }

    /** Le doador e data dos campos. O construtor de Doacao valida. */
    private Doacao criarDoacaoDoFormulario() throws DoacaoInvalidaException {
        LocalDate data = FormularioItem.lerData(txtData.getText(), "recebimento");
        return new Doacao(txtDoador.getText(), data);
    }

    private void adicionarItemAoRascunho() {
        if (tabela.getSelectedRow() >= 0) {
            Mensagens.aviso(this, "Para incluir item em uma doação já salva, use a aba \"Estoque\".\n"
                    + "Para cadastrar uma doação nova, clique em \"Limpar\".");
            return;
        }
        try {
            Doacao doacao = criarDoacaoDoFormulario();
            Item item = formItem.criarItem();
            doacao.validarItem(item); // regra: item vencido na chegada e recusado
            rascunho.addElement(item);
            formItem.limpar();
        } catch (DoacaoInvalidaException ex) {
            Mensagens.regra(this, ex);
        }
    }

    private void removerItemDoRascunho() {
        int indice = lstRascunho.getSelectedIndex();
        if (indice >= 0) {
            rascunho.remove(indice);
        }
    }

    /** Caminho do botao Salvar: tela -> modelo (valida) -> DAO (INSERT em transacao). */
    private void salvar() {
        if (tabela.getSelectedRow() >= 0) {
            Mensagens.aviso(this, "Há uma doação selecionada na tabela. Clique em \"Limpar\" para cadastrar uma nova.");
            return;
        }
        try {
            Doacao doacao = criarDoacaoDoFormulario();
            for (int i = 0; i < rascunho.size(); i++) {
                doacao.adicionarItem(rascunho.get(i));
            }
            doacaoDAO.salvar(doacao);
            Mensagens.sucesso(this, "Doação #" + doacao.getId() + " salva com "
                    + doacao.getItens().size() + " item(ns) e " + doacao.getTotalUnidades() + " unidade(s).");
            limparFormulario();
            recarregar();
        } catch (DoacaoInvalidaException ex) {
            Mensagens.regra(this, ex);
        } catch (PersistenciaException ex) {
            Mensagens.banco(this, ex);
            recarregar(); // mostra que nada ficou gravado (rollback)
        }
    }

    private void alterarDoador() {
        Doacao selecionada = doacaoSelecionada();
        if (selecionada == null) {
            Mensagens.aviso(this, "Selecione uma doação na tabela.");
            return;
        }
        try {
            selecionada.setDoador(txtDoador.getText());
            doacaoDAO.atualizar(selecionada);
            Mensagens.sucesso(this, "Doador da doação #" + selecionada.getId() + " alterado.");
            limparFormulario();
            recarregar();
        } catch (DoacaoInvalidaException ex) {
            Mensagens.regra(this, ex);
        } catch (PersistenciaException ex) {
            Mensagens.banco(this, ex);
        }
    }

    private void excluir() {
        Doacao selecionada = doacaoSelecionada();
        if (selecionada == null) {
            Mensagens.aviso(this, "Selecione uma doação na tabela.");
            return;
        }
        String pergunta = "Excluir a doação " + selecionada + "?\nOs " + selecionada.getItens().size()
                + " item(ns) dela também serão excluídos.";
        if (!Mensagens.confirmar(this, pergunta)) {
            return;
        }
        try {
            doacaoDAO.excluir(selecionada.getId());
            limparFormulario();
            recarregar();
        } catch (PersistenciaException ex) {
            Mensagens.banco(this, ex);
        }
    }

    private Doacao doacaoSelecionada() {
        int linha = tabela.getSelectedRow();
        return linha < 0 ? null : doacoes.get(linha);
    }

    private void mostrarSelecionada() {
        Doacao doacao = doacaoSelecionada();
        if (doacao == null) {
            return;
        }
        txtDoador.setText(doacao.getDoador());
        txtData.setText(doacao.getDataRecebimento().format(Item.FORMATO_DATA));
        txtData.setEditable(false);
        rascunho.clear();
        for (Item item : doacao.getItens()) {
            rascunho.addElement(item);
        }
    }

    private void limparFormulario() {
        tabela.clearSelection();
        txtDoador.setText("");
        txtData.setEditable(true);
        txtData.setText(LocalDate.now().format(Item.FORMATO_DATA));
        rascunho.clear();
        formItem.limpar();
    }

    @Override
    public void recarregar() {
        try {
            doacoes = doacaoDAO.listar();
        } catch (PersistenciaException ex) {
            Mensagens.banco(this, ex);
            return;
        }
        modeloTabela.setRowCount(0);
        for (Doacao d : doacoes) {
            modeloTabela.addRow(new Object[]{
                    d.getId(), d.getDoador(), d.getDataRecebimento().format(Item.FORMATO_DATA),
                    d.getItens().size(), d.getTotalUnidades()});
        }
    }
}
