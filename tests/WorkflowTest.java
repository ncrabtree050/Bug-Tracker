import model.Bug;
import repository.*;
import service.*;

public class WorkflowTest {
    private static int checks;
    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
        checks++;
        System.out.println("PASS: " + label);
    }
    public static void main(String[] args) {
        UserRepository users = new UserRepository();
        BugRepository repository = new BugRepository();
        AuthService auth = new AuthService(users);
        BugService bugs = new BugService(repository);
        AssignmentService assignments = new AssignmentService(repository, users);
        for (String name : new String[]{"reporter01", "admin01", "teesee23", "dev02"})
            check(auth.login(name, "123") != null, "Demo login: " + name);
        check(auth.login("reporter01", "wrong") == null, "Wrong password rejected");
        check(auth.login("missing", "123") == null, "Unknown user rejected");
        check(auth.login(null, "123") == null, "Null username rejected");
        check(auth.login("reporter01", " ") == null, "Blank password rejected");
        for (int field = 0; field < 3; field++) {
            String[] values = {"Title", "Description", "Steps"};
            values[field] = " ";
            boolean rejected = false;
            try { bugs.submitBug(values[0], values[1], values[2], "High", "High", "reporter01"); }
            catch (IllegalArgumentException expected) { rejected = true; }
            check(rejected, "Required field " + field + " rejected when blank");
        }
        check(bugs.getAllBugs().isEmpty(), "Invalid reports do not persist");
        Bug bug = bugs.submitBug(" Login error ", " Error text ", " Open login ", "High", "High", "reporter01");
        check(bug.getId() == 1001 && bug.getTitle().equals("Login error"), "Report created and trimmed");
        check(bugs.countOpenUnassignedBugs() == 1, "Admin notification count");
        check(bugs.getReporterBugs("reporter01").size() == 1, "Reporter sees own report");
        check(bugs.getReporterBugs("other").isEmpty(), "Reporter filter isolates reports");
        check(!assignments.assignBug(9999, "teesee23"), "Missing report assignment rejected");
        check(!assignments.assignBug(1001, "reporter01"), "Non-developer assignment rejected");
        check(assignments.assignBug(1001, "teesee23"), "Admin assigns developer");
        check(bugs.countOpenUnassignedBugs() == 0 && bugs.countNewAssignmentsForDeveloper("teesee23") == 1, "Assignment notification counts");
        check(bugs.getDeveloperBugs("dev02").isEmpty(), "Other developer cannot see assigned report");
        check(!bugs.updateStatus(1001, "dev02", "Closed") && bug.getStatus().equals("Assigned"), "Other developer cannot update report");
        check(!bugs.updateStatus(9999, "teesee23", "Closed"), "Missing report update rejected");
        for (String status : new String[]{"In Progress", "Testing", "Resolved", "Closed"})
            check(bugs.updateStatus(1001, "teesee23", status) && bug.getStatus().equals(status), "Assigned developer sets " + status);
        check(bugs.countNewAssignmentsForDeveloper("teesee23") == 0, "Assignment notification clears after progress");
        check(new BugRepository().findAll().isEmpty(), "New session starts empty");
        System.out.println("RESULT: " + checks + " checks passed.");
    }
}
