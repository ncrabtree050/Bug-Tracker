package repository;

import java.util.ArrayList;
import java.util.List;
import model.Bug;

public class BugRepository {
    private final List<Bug> bugs = new ArrayList<>();
    private int nextId = 1001;

    public Bug save(String title, String description, String stepsToReproduce,
                    String severity, String priority, String reporter) {
        Bug bug = new Bug(nextId, title, description, stepsToReproduce, severity, priority, reporter);
        bugs.add(bug);
        nextId++;
        return bug;
    }

    public List<Bug> findAll() {
        return new ArrayList<>(bugs);
    }

    public Bug findById(int id) {
        for (Bug bug : bugs) {
            if (bug.getId() == id) {
                return bug;
            }
        }
        return null;
    }

    public List<Bug> findByReporter(String reporterUsername) {
        List<Bug> result = new ArrayList<>();
        for (Bug bug : bugs) {
            if (bug.getReporter().equalsIgnoreCase(reporterUsername)) {
                result.add(bug);
            }
        }
        return result;
    }

    public List<Bug> findByAssignedDeveloper(String developerUsername) {
        List<Bug> result = new ArrayList<>();
        for (Bug bug : bugs) {
            if (bug.getAssignedDeveloper().equalsIgnoreCase(developerUsername)) {
                result.add(bug);
            }
        }
        return result;
    }

    public int countOpenUnassignedBugs() {
        int count = 0;
        for (Bug bug : bugs) {
            if (bug.getStatus().equalsIgnoreCase("Open")
                    && bug.getAssignedDeveloper().equalsIgnoreCase("Unassigned")) {
                count++;
            }
        }
        return count;
    }

    public int countNewAssignmentsForDeveloper(String developerUsername) {
        int count = 0;
        for (Bug bug : bugs) {
            if (bug.getAssignedDeveloper().equalsIgnoreCase(developerUsername)
                    && bug.getStatus().equalsIgnoreCase("Assigned")) {
                count++;
            }
        }
        return count;
    }
}
