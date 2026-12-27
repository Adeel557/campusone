package edu.campusone.ui.components;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Generic read-only table model backed by an ArrayList. Screens describe their
 * columns with lambdas and simply call {@link #setRows(List)} whenever data is
 * reloaded from the database.
 */
public class SimpleTableModel<T> extends AbstractTableModel {

    public record Column<T>(String name, int preferredWidth, Function<T, Object> extractor) {
    }

    private final List<Column<T>> columns;
    private List<T> rows = new ArrayList<>();

    public SimpleTableModel(List<Column<T>> columns) {
        this.columns = new ArrayList<>(columns);
    }

    public void setRows(List<T> newRows) {
        this.rows = newRows == null ? new ArrayList<>() : new ArrayList<>(newRows);
        fireTableDataChanged();
    }

    public T getRowAt(int rowIndex) {
        return rows.get(rowIndex);
    }

    public List<T> getRows() {
        return new ArrayList<>(rows);
    }

    public Column<T> getColumnDefinition(int columnIndex) {
        return columns.get(columnIndex);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return columns.size();
    }

    @Override
    public String getColumnName(int column) {
        return columns.get(column).name();
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        T row = rows.get(rowIndex);
        return row == null ? null : columns.get(columnIndex).extractor().apply(row);
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        for (T row : rows) {
            if (row != null) {
                Object value = columns.get(columnIndex).extractor().apply(row);
                if (value != null) {
                    return value.getClass();
                }
            }
        }
        return Object.class;
    }
}
