package service;

import java.util.List;
import model.Bug;
import repository.BugRepository;

public class BugService {
    private final BugRepository bugRepository;

    public BugService(BugRepository bugRepository) {
        this.bugRepository = bugRepository;
    }

    public Bug submitBug(String title, String description, String stepsToReproduce,
                         String severity, String priority, String reporter) {
        validateRequired(title, "Title");
        validateRequired(description, "Description");
        validateRequired(stepsToReproduce, "Steps to reproduce");
        return bugRepository.save(title.trim(), description.trim(), stepsToReproduce.trim(), severity, priority, reporter);
    }

    public List<Bug> getAllBugs() {
        return bugRepository.findAll();
    }

    public List<Bug> getReporterBugs(String reporterUsername) {
        return bugRepository.findByReporter(reporterUsername);
    }

    public List<Bug> getDeveloperBugs(String developerUsername) {
        return bugRepository.findByAssignedDeveloper(developerUsername);
    }

    public int countOpenUnassignedBugs() {
        return bugRepository.countOpenUnassignedBugs();
    }

    public int countNewAssignmentsForDeveloper(String developerUsername) {
        return bugRepository.countNewAssignmentsForDeveloper(developerUsername);
    }

    public boolean updateStatus(int bugId, String developerUsername, String newStatus) {
        Bug bug = bugRepository.findById(bugId);
        if (bug == null) {
            return false;
        }
        if (!bug.getAssignedDeveloper().equalsIgnoreCase(developerUsername)) {
            return false;
        }
        bug.setStatus(newStatus);
        return true;
    }

    private void validateRequired(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }
}
