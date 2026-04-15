package service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import model.Bug;
import repository.BugRepository;

public class BugService {
    private final BugRepository bugRepository;

    public BugService(BugRepository bugRepository) {
        this.bugRepository = bugRepository;
    }

    public Bug submitBug(String title, String description, String steps, String severity,
                         String priority, String reporter) {
        Bug bug = new Bug(title, description, steps, severity, priority, reporter);
        bugRepository.add(bug);
        return bug;
    }

    public List<Bug> getAllBugs() {
        return bugRepository.findAll();
    }

    public List<Bug> getDeveloperBugs(String developerUsername) {
        return bugRepository.findByAssignedDeveloper(developerUsername);
    }

    public boolean updateStatus(int bugId, String newStatus) {
        Bug bug = bugRepository.findById(bugId);
        if (bug == null) {
            return false;
        }

        bug.setStatus(newStatus);
        return true;
    }

    public Bug findBugById(int bugId) {
        return bugRepository.findById(bugId);
    }

    public int getWorkloadCount(String username) {
        int count = 0;
        List<Bug> allBugs = bugRepository.findAll(); // Fetches shared list
        
        for (Bug bug : allBugs) {
            if (bug.getAssignedDeveloper().equalsIgnoreCase(username)) {
                count++;
            }
        }
        return count;
    }

    public Map<String, Integer> getStatistics() {
        List<Bug> allBugs = bugRepository.findAll();
        Map<String, Integer> stats = new HashMap<>();

        // Initialize counters
        int open = 0, inDev = 0, resolved = 0, urgent = 0;

        for (Bug bug : allBugs) {
            String status = bug.getStatus();
            String priority = bug.getPriority();

            // Categorize by Status
            if (status.equalsIgnoreCase("Open")) open++;
            else if (status.equalsIgnoreCase("In Development")) inDev++;
            else if (status.equalsIgnoreCase("Resolved")) resolved++;

            // Categorize by Priority
            if (priority.equalsIgnoreCase("Urgent") || priority.equalsIgnoreCase("High")) {
                urgent++;
            }
        }

        stats.put("Total", allBugs.size());
        stats.put("Open", open);
        stats.put("InDevelopment", inDev);
        stats.put("Resolved", resolved);
        stats.put("Urgent", urgent);

        return stats;
    }
}
