package repository;

import java.util.ArrayList;
import java.util.List;
import model.Bug;

public class BugRepository {
    private final List<Bug> bugs;

    public BugRepository() {
        bugs = new ArrayList<>();
    }

    public void add(Bug bug) {
        bugs.add(bug);
    }

    public Bug findById(int bugId) {
        for (Bug bug : bugs) {
            if (bug.getId() == bugId) {
                return bug;
            }
        }
        return null;
    }

    public List<Bug> findAll() {
        return new ArrayList<>(bugs);
    }

    public List<Bug> findByAssignedDeveloper(String developerUsername) {
        List<Bug> assignedBugs = new ArrayList<>();

        for (Bug bug : bugs) {
            if (bug.getAssignedDeveloper().equalsIgnoreCase(developerUsername)) {
                assignedBugs.add(bug);
            }
        }

        return assignedBugs;
    }
}
