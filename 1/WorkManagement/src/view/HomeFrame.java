package view;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

public final class HomeFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final DefaultTableModel tableModel =
            new DefaultTableModel(new String[] {"ID", "ФИО", "Телефон"}, 0) {
                private static final long serialVersionUID = 1L;

                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }

                @Override
                public Class<?> getColumnClass(int column) {
                    return column == 0 ? Long.class : String.class;
                }
            };
    private final JTable table = new JTable(tableModel);
    private final JButton addButton = new JButton("Добавить");
    private final JButton editButton = new JButton("Изменить");
    private final JButton deleteButton = new JButton("Удалить");
    private final JButton openButton = new JButton("Открыть");
    private final JButton previousButton = new JButton("Назад");
    private final JButton nextButton = new JButton("Вперёд");
    private final JTextField lastNameFilter = new JTextField(14);
    private final JTextField minSalaryFilter = new JTextField(6);
    private final JTextField maxSalaryFilter = new JTextField(6);
    private final JTextField[] filterFields = {lastNameFilter, minSalaryFilter, maxSalaryFilter};
    private final JButton applyFilterButton = new JButton("Применить");
    private final JButton resetFilterButton = new JButton("Сброс");
    private final JLabel summaryLabel = new JLabel(" ");
    private final JLabel pageLabel = new JLabel(" ");

    public HomeFrame() {
        super("Сотрудники");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.add(summaryLabel, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(addButton);
        actions.add(editButton);
        actions.add(deleteButton);
        actions.add(openButton);
        toolbar.add(actions, BorderLayout.EAST);
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.add(toolbar, BorderLayout.NORTH);

        JPanel filters = new JPanel(new GridBagLayout());
        String[] filterNames = {"filterLastName", "filterMinSalary", "filterMaxSalary"};
        String[] filterLabels = {"Фамилия", "Оклад от", "до"};
        for (int index = 0; index < filterFields.length; index++) {
            JLabel label = new JLabel(filterLabels[index]);
            label.setLabelFor(filterFields[index]);
            filterFields[index].setName(filterNames[index]);
            GridBagConstraints labelConstraints = new GridBagConstraints();
            labelConstraints.gridx = index * 2;
            labelConstraints.insets = new Insets(0, index == 0 ? 0 : 12, 0, 6);
            filters.add(label, labelConstraints);
            GridBagConstraints fieldConstraints = new GridBagConstraints();
            fieldConstraints.gridx = index * 2 + 1;
            fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
            fieldConstraints.weightx = index == 0 ? 2 : 1;
            filters.add(filterFields[index], fieldConstraints);
        }
        GridBagConstraints applyConstraints = new GridBagConstraints();
        applyConstraints.gridx = 6;
        applyConstraints.insets = new Insets(0, 12, 0, 8);
        filters.add(applyFilterButton, applyConstraints);
        GridBagConstraints resetConstraints = new GridBagConstraints();
        resetConstraints.gridx = 7;
        filters.add(resetFilterButton, resetConstraints);
        top.add(filters, BorderLayout.SOUTH);
        content.add(top, BorderLayout.NORTH);

        table.setName("employeesTable");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(28);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(false);
        table.setIntercellSpacing(new Dimension(8, 0));
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.getColumnModel().getColumn(0).setPreferredWidth(70);
        table.getColumnModel().getColumn(0).setMaxWidth(100);
        table.getColumnModel().getColumn(1).setPreferredWidth(420);
        table.getColumnModel().getColumn(2).setPreferredWidth(200);
        content.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel pagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pagination.add(previousButton);
        pagination.add(pageLabel);
        pagination.add(nextButton);
        content.add(pagination, BorderLayout.SOUTH);

        openButton.setEnabled(false);
        editButton.setEnabled(false);
        deleteButton.setEnabled(false);
        previousButton.setEnabled(false);
        nextButton.setEnabled(false);
        setContentPane(content);
        setMinimumSize(new Dimension(620, 400));
        setSize(820, 560);
        setLocationRelativeTo(null);
    }

    public void setRows(Object[][] rows) {
        tableModel.setRowCount(0);
        for (Object[] row : rows) {
            tableModel.addRow(row);
        }
    }

    public int getSelectedRow() {
        return table.getSelectedRow();
    }

    public String getLastNameFilter() {
        return lastNameFilter.getText();
    }

    public String getMinSalaryFilter() {
        return minSalaryFilter.getText();
    }

    public String getMaxSalaryFilter() {
        return maxSalaryFilter.getText();
    }

    public void clearFilterFields() {
        for (JTextField field : filterFields) {
            field.setText("");
        }
    }

    public void setFilterEnabled(boolean enabled) {
        for (JTextField field : filterFields) {
            field.setEnabled(enabled);
        }
        applyFilterButton.setEnabled(enabled);
        resetFilterButton.setEnabled(enabled);
    }

    public void setOnApplyFilter(Runnable action) {
        applyFilterButton.addActionListener(event -> action.run());
        for (JTextField field : filterFields) {
            field.addActionListener(event -> action.run());
        }
    }

    public void setOnResetFilter(Runnable action) {
        resetFilterButton.addActionListener(event -> action.run());
    }

    public void setSummary(String summary) {
        summaryLabel.setText(summary);
    }

    public void setPageLabel(String page) {
        pageLabel.setText(page);
    }

    public void setOpenEnabled(boolean enabled) {
        openButton.setEnabled(enabled);
    }

    public void setAddEnabled(boolean enabled) {
        addButton.setEnabled(enabled);
    }

    public void setEditEnabled(boolean enabled) {
        editButton.setEnabled(enabled);
    }

    public void setDeleteEnabled(boolean enabled) {
        deleteButton.setEnabled(enabled);
    }

    public void setDeleting(boolean deleting) {
        deleteButton.setText(deleting ? "Удаление…" : "Удалить");
        setCursor(
                Cursor.getPredefinedCursor(deleting ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    public void setNavigationEnabled(boolean previous, boolean next) {
        previousButton.setEnabled(previous);
        nextButton.setEnabled(next);
    }

    public void setOnAdd(Runnable action) {
        addButton.addActionListener(event -> action.run());
    }

    public void setOnEdit(Runnable action) {
        editButton.addActionListener(event -> action.run());
    }

    public void setOnDelete(Runnable action) {
        deleteButton.addActionListener(event -> action.run());
    }

    public void setOnOpen(Runnable action) {
        openButton.addActionListener(event -> action.run());
        table.addMouseListener(
                new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent event) {
                        if (event.getButton() == MouseEvent.BUTTON1
                                && event.getClickCount() == 2
                                && table.rowAtPoint(event.getPoint()) >= 0) {
                            action.run();
                        }
                    }
                });
        table.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"), "open");
        table.getActionMap()
                .put(
                        "open",
                        new AbstractAction() {
                            private static final long serialVersionUID = 1L;

                            @Override
                            public void actionPerformed(ActionEvent event) {
                                action.run();
                            }
                        });
    }

    public void setOnSelectionChanged(Runnable action) {
        table.getSelectionModel()
                .addListSelectionListener(
                        event -> {
                            if (!event.getValueIsAdjusting()) {
                                action.run();
                            }
                        });
    }

    public void setOnPreviousPage(Runnable action) {
        previousButton.addActionListener(event -> action.run());
    }

    public void setOnNextPage(Runnable action) {
        nextButton.addActionListener(event -> action.run());
    }

    public void setOnClose(Runnable action) {
        addWindowListener(
                new WindowAdapter() {
                    @Override
                    public void windowClosing(WindowEvent event) {
                        action.run();
                    }

                    @Override
                    public void windowClosed(WindowEvent event) {
                        action.run();
                    }
                });
    }

    public void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Ошибка", JOptionPane.ERROR_MESSAGE);
    }

    public boolean confirmDeletion(String message) {
        Object[] options = {"Удалить", "Отмена"};
        return JOptionPane.showOptionDialog(
                        this,
                        message,
                        "Удаление сотрудника",
                        JOptionPane.DEFAULT_OPTION,
                        JOptionPane.WARNING_MESSAGE,
                        null,
                        options,
                        options[1])
                == 0;
    }
}
