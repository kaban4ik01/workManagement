package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;

public final class DetailFrame extends JDialog {
    private static final long serialVersionUID = 1L;

    private final JTextField[] values = new JTextField[7];
    private final JButton closeButton = new JButton("Закрыть");

    public DetailFrame(JFrame owner) {
        super(owner, "Сотрудник", ModalityType.MODELESS);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBorder(BorderFactory.createEmptyBorder(20, 20, 16, 20));
        JPanel fields = new JPanel(new GridBagLayout());
        String[] labels = {"ID", "Фамилия", "Имя", "Отчество", "Телефон", "Email", "Оклад"};
        for (int row = 0; row < labels.length; row++) {
            GridBagConstraints labelConstraints = new GridBagConstraints();
            labelConstraints.gridx = 0;
            labelConstraints.gridy = row;
            labelConstraints.anchor = GridBagConstraints.LINE_START;
            labelConstraints.insets = new Insets(5, 0, 5, 20);
            JLabel label = new JLabel(labels[row]);
            fields.add(label, labelConstraints);

            JTextField value = new JTextField(25);
            value.setName("detailValue" + row);
            value.setEditable(false);
            value.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
            value.setOpaque(false);
            label.setLabelFor(value);
            values[row] = value;

            GridBagConstraints valueConstraints = new GridBagConstraints();
            valueConstraints.gridx = 1;
            valueConstraints.gridy = row;
            valueConstraints.weightx = 1;
            valueConstraints.fill = GridBagConstraints.HORIZONTAL;
            fields.add(value, valueConstraints);
        }
        content.add(fields, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttons.add(closeButton);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().setDefaultButton(closeButton);
        setMinimumSize(new Dimension(460, 360));
        pack();
        setLocationRelativeTo(owner);
    }

    public void setDetails(String[] details) {
        for (int row = 0; row < values.length; row++) {
            values[row].setText(details[row]);
            values[row].setCaretPosition(0);
        }
    }

    public void setOnClose(Runnable action) {
        closeButton.addActionListener(event -> action.run());
        getRootPane()
                .getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "close");
        getRootPane()
                .getActionMap()
                .put(
                        "close",
                        new AbstractAction() {
                            private static final long serialVersionUID = 1L;

                            @Override
                            public void actionPerformed(ActionEvent event) {
                                action.run();
                            }
                        });
        addWindowListener(
                new WindowAdapter() {
                    @Override
                    public void windowClosed(WindowEvent event) {
                        action.run();
                    }
                });
    }

    public void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Ошибка", JOptionPane.ERROR_MESSAGE);
    }
}
