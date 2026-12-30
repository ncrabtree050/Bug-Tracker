package tests;

import tests.server.ServerSecurityTest;

public final class TestSuite {
    private TestSuite() {
    }

    public static void main(String[] args) throws Exception {
        ServerSecurityTest.runAll();
        System.out.println("All local security, workflow-rule, legacy parsing, and synthetic HTTP smoke tests passed.");
        if (args.length == 1 && "--unit-only".equals(args[0])) {
            return;
        }
        try {
            DatabaseIntegrationSuite.runIfConfigured();
        } catch (Exception ex) {
            System.err.println("PostgreSQL integration tests failed: " + ex.getClass().getSimpleName()
                    + ". Database details and credentials were not printed.");
            System.exit(1);
        }
    }
}