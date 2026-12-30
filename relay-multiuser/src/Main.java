import server.ServerApplication;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        try {
            ServerApplication.start();
        } catch (Exception ex) {
            System.err.println("Issue Desk could not start: " + ex.getMessage());
            System.exit(1);
        }
    }
}
