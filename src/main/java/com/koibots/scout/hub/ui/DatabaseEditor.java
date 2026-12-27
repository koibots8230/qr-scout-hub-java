package com.koibots.scout.hub.ui;

import java.awt.BorderLayout;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import javax.swing.AbstractAction;
import javax.swing.InputMap;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.event.TableModelListener;
import javax.swing.table.AbstractTableModel;

/**
 * A dialog for editing a project database.
 */
public class DatabaseEditor
    extends JFrame
    implements Refreshable
{
    private static final long serialVersionUID = -3761102509155330653L;

    public interface Datasource {
        public List<String[]> getData();
    }

    public interface RecordUpdater {
        void updateRecord(String[] record) throws Exception;
    }

    private DatabaseEditorTableModel tableModel;
    private final JTable _table;
    private final Datasource _datasource;
    private final RecordUpdater _recordUpdater;

    public DatabaseEditor(Datasource datasource, RecordUpdater recordUpdater) {
        _datasource = datasource;
        _recordUpdater = recordUpdater;

        setTitle("Database Editor");

        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        UIUtils.setupCloseBehavior(getRootPane(), UIUtils.windowClosingAction);

        JPanel contents = new JPanel(new BorderLayout());

        _table = new JTable(tableModel = new DatabaseEditorTableModel());
        _table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        contents.add(new JScrollPane(_table), BorderLayout.CENTER);

        // Allow multi-row selection
        _table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);

        // Determine platform shortcut mask (Cmd on macOS, Ctrl elsewhere)
        int menuMask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();

        InputMap im = _table.getInputMap(JTable.WHEN_FOCUSED);

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, menuMask), "deleteRows");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, menuMask), "deleteRows"); // For full keyboards

        _table.getActionMap().put("deleteRows", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deleteSelectedRows(_table);
            }
        });
        JPanel status = new JPanel();
        status.add(new JLabel("You are live-editing the database. All edits are final and not undoable. Press ESC to cancel an edit."));
        contents.add(status, BorderLayout.SOUTH);

        setContentPane(contents);

        refresh();

        pack();
    }

    private void setData(List<String[]> data) {
        if (_table.isEditing()) {
            _table.getCellEditor().stopCellEditing();
        }

        tableModel.setData(data);
    }

    public String[] getData(int row) {
        return tableModel.getData(row);
    }

    public void addTableListener(TableModelListener listener) {
        tableModel.addTableModelListener(listener);
    }

    private void deleteSelectedRows(JTable table) {
        int[] selected = table.getSelectedRows();
        if (selected.length == 0) {
            return;
        }

        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }

        tableModel.toggleDeleted(selected);
    }

    private class DatabaseEditorTableModel
        extends AbstractTableModel
    {
        private static final long serialVersionUID = 7459728010401667042L;
        private List<String[]> _data;

        public DatabaseEditorTableModel() {
            _data = new ArrayList<>();
            _data.add(new String[0]); // Empty data to start with empty header
        }

        public void setData(List<String[]> data) {
            _data = data;

            // Let listeners like JTable know that the structure of the
            // table including headings, column and row count, and
            // cell data types have changed.
            fireTableStructureChanged();
        }

        public String[] getData(int row) {
            // Row 0 is the header
            return _data.get(row + 1);
        }

        @Override
        public int getRowCount() {
            // _data[0] contains the headers, so the row count is one less
            return _data.size() - 1;
        }

        @Override
        public int getColumnCount() {
            return _data.get(0).length;
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            // Disallow modification of the id and deleted fields
            return column > 1;
        }

        @Override
        public String getColumnName(int column) {
            return _data.get(0)[column];
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return String.class;
        }

        @Override
        public Object getValueAt(int row, int column) {
            // Row 0 is the header
            return _data.get(row + 1)[column];
        }

        @Override
        public void setValueAt(Object value, int row, int column) {
            // Row 0 is the header
            String[] data = _data.get(row + 1);

            // Save this in case of error
            String oldValue = data[column];

            if(Objects.equals(oldValue, value)) {
System.out.println("Not bothering to change old value " + oldValue + " to " + value);
                // No actual change; don't bother to do anything
                return;
            }

System.out.println("Updating row " + row + " column " + column + " with value " + value + " for ID=" + data[0]);
            data[column] = (String)value;

            try {
                // Persist the user's edit.
                _recordUpdater.updateRecord(data);

                fireTableCellUpdated(row, column);
            } catch (Exception e) {
                UIUtils.showError(e, DatabaseEditor.this);

                data[column] = oldValue;
                fireTableCellUpdated(row, column);
            }
        }

        public void toggleDeleted(int[] rows) {
            if (rows == null || rows.length == 0) {
                return;
            }

            Arrays.sort(rows);

            int start = rows[0];
            int end = rows[0];

            for (int i = 0; i < rows.length; i++) {
                int row = rows[i];

                String[] data = _data.get(row + 1);
                boolean deleted = Boolean.parseBoolean(data[1]);

                // Toggle deleted flag in the data
                data[1] = Boolean.toString(!deleted);

                try {
                    _recordUpdater.updateRecord(data);
                } catch (Exception e) {
                    data[1] = Boolean.toString(deleted);

                    UIUtils.showError(e, DatabaseEditor.this);
                }

                if (i > 0 && rows[i] == rows[i - 1] + 1) {
                    // Still contiguous
                    end = rows[i];
                } else {
                    // End of contiguous block → fire event
                    // NOTE: Row 0 is the header
                    fireTableRowsUpdated(start, end);
                    start = row;
                    end = row;
                }
            }

            fireTableRowsUpdated(start, end);
        }
    }

    @Override
    public void refresh() {
        // Load the data in a separate thread
        new Thread(() -> {
            List<String[]> data = _datasource.getData();

            SwingUtilities.invokeLater(() -> setData(data));
        }).start();
    }
}
