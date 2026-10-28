# Application screenshots

These PNGs capture the running original Java Swing UI on Windows with JDK 17.0.19. Synthetic reports are seeded with the application's services by `tests/ScreenshotDemo.java`. The source UI and original scripts are unchanged.

| File | View |
| --- | --- |
| login.png | Login form |
| reporter.png | Reporter dashboard with two submitted demo reports |
| admin.png | Admin dashboard with reports ready for assignment |
| developer.png | Developer dashboard with report 1001 assigned and In Progress |

The capture helper opens a 1440 by 1000 window, briefly keeps it on top, captures only its content area with Java AWT Robot, and closes it. Keep the desktop unlocked and avoid overlapping windows while capturing. Each command starts a fresh session. Images were visually inspected after capture.

```bat
build.bat
javac -cp out -d out tests\ScreenshotDemo.java
java -cp out ScreenshotDemo login
java -cp out ScreenshotDemo reporter
java -cp out ScreenshotDemo admin
java -cp out ScreenshotDemo developer
```
