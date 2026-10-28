# Verification results

Verified October 27, 2026 (America/Chicago), on Windows with Eclipse Temurin OpenJDK / javac 17.0.19.

## Results

| Check | Result |
| --- | --- |
| Clean compilation with original build.bat and no pre-existing out directory | PASS |
| Source and original script comparison against supplied local ZIP | PASS, 18 of 18 SHA-256 hashes match |
| Automated workflow suite | PASS, 29 checks |
| Login, reporter, admin and developer window construction and capture | PASS, all four captured and visually inspected |

The workflow suite covers all four demo logins, incorrect and missing credentials, three required report fields, rejected reports not persisting, ID allocation and trimming, reporter filtering, invalid assignments, successful assignment, notification counts, developer filtering, rejecting status updates by another developer, missing bug IDs, four status updates, and an empty new repository session.

## Reproduce

From the repository root in Command Prompt, with a JDK on PATH:

```bat
build.bat
javac -cp out -d out tests\WorkflowTest.java
java -cp out WorkflowTest
```

Expected final line: `RESULT: 29 checks passed.` The test throws AssertionError and exits unsuccessfully if any check fails. The test uses fresh in-memory repositories and no external services.

For a clean build, use a fresh checkout with no `out/` directory. The original build script does not clean old output itself.

## Scope and limitations

- Original `test.bat` calls `build.bat` and launches `Main`. It contains no automated assertions. It is preserved unchanged.
- The automated suite exercises services and repositories. It does not simulate a complete human click-through or verify every UI listener.
- ScreenshotDemo opens the original Swing views and seeds synthetic reports through application services. Screenshots are actual screen captures, not mockups. Screenshot creation is not a full GUI regression suite.
- The reporter form clips at smaller window heights. Resize or maximize the window for the complete form. Screenshots use a 1440 by 1000 outer window.
- Data is session-only. Passwords are plaintext demo values. Status and role validation is limited at the service layer. No production-security or persistence guarantees are claimed.
- No CI run is claimed. Results above were obtained locally.
