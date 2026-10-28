package app;

import repository.BugRepository;
import repository.UserRepository;
import service.AssignmentService;
import service.AuthService;
import service.BugService;

public class AppContext {
    public static final BugRepository bugRepository = new BugRepository();
    public static final UserRepository userRepository = new UserRepository();
    public static final AuthService authService = new AuthService(userRepository);
    public static final BugService bugService = new BugService(bugRepository);
    public static final AssignmentService assignmentService = new AssignmentService(bugRepository, userRepository);
}
