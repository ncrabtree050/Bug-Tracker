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

    public String assignBug(int bugId, String developerUsername) {
        Bug bug = bugRepository.findById(bugId);
        if (bug == null) {
            return "Bug not found.";
        }

        if (!userRepository.developerExists(developerUsername)) {
            return "Developer username not found.";
        }

        bug.setAssignedDeveloper(developerUsername);
        bug.setStatus("In Development");
        return "Bug " + bugId + " assigned to " + developerUsername + ".";
    }
}
