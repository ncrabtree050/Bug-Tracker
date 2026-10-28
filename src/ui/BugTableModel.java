package ui;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import model.Bug;

public class BugTableModel extends AbstractTableModel {
    private final String[] columns = {"ID", "Title", "Severity", "Priority", "Status", "Reporter", "Developer", "Created"};
    private List<Bug> bugs = new ArrayList<>();

    public void setBugs(List<Bug> bugs) {
        this.bugs = bugs;
        fireTableDataChanged();
    }

    public Bug getBugAt(int row) {
        if (row < 0 || row >= bugs.size()) {
            return null;
        }
        return bugs.get(row);
    }

    @Override
    public int getRowCount() {
        return bugs.size();
    }

    @Override
    public int getColumnCount() {
        return columns.length;
    }

    @Override
    public String getColumnName(int column) {
        return columns[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Bug bug = bugs.get(rowIndex);
        switch (columnIndex) {
            case 0: return bug.getId();
            case 1: return bug.getTitle();
            case 2: return bug.getSeverity();
            case 3: return bug.getPriority();
            case 4: return bug.getStatus();
            case 5: return bug.getReporter();
            case 6: return bug.getAssignedDeveloper();
            case 7: return bug.getFormattedCreatedAt();
            default: return "";
        }
    }
}
