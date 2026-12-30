package service;

import model.Bug;
import repository.BugRepository;
import repository.UserRepository;

public class AssignmentService {
    private final BugRepository bugRepository;
    private final UserRepository userRepository;

    public AssignmentService(BugRepository bugRepository, UserRepository userRepository) {
        this.bugRepository = bugRepository;
        this.userRepository = userRepository;
    }

    public boolean assignBug(int bugId, String developerUsername) {
        Bug bug = bugRepository.findById(bugId);
        if (bug == null) {
            return false;
        }
        if (!userRepository.developerExists(developerUsername)) {
            return false;
        }
        bug.setAssignedDeveloper(developerUsername.trim());
        bug.setStatus("Assigned");
        return true;
    }
}
