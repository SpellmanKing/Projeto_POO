package view;

import exception.DoacaoInvalidaException;
import exception.PersistenciaException;

import javax.swing.JOptionPane;
import java.awt.Component;

/** Caixas de dialogo padronizadas da aplicacao. */
public final class Mensagens {

    private Mensagens() {
    }

    /** Regra de negocio violada (excecao personalizada). */
    public static void regra(Component pai, DoacaoInvalidaException e) {
        JOptionPane.showMessageDialog(pai, e.getMessage(), "Regra do banco de alimentos", JOptionPane.WARNING_MESSAGE);
    }

    /** Problema com o banco de dados. */
    public static void banco(Component pai, PersistenciaException e) {
        JOptionPane.showMessageDialog(pai, e.getMessage(), "Banco de dados", JOptionPane.ERROR_MESSAGE);
    }

    public static void sucesso(Component pai, String texto) {
        JOptionPane.showMessageDialog(pai, texto, "Pronto", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void aviso(Component pai, String texto) {
        JOptionPane.showMessageDialog(pai, texto, "Atenção", JOptionPane.WARNING_MESSAGE);
    }

    public static boolean confirmar(Component pai, String texto) {
        return JOptionPane.showConfirmDialog(pai, texto, "Confirmar", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }
}
