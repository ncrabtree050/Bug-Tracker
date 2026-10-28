# Source preservation

The supplied local BugTracker_Final folder was used as the source for this import. Its 15 Java source files and three batch scripts were compared byte for byte (SHA-256) against the sibling BugTracker_Final.zip archive before archiving the console prototype. All 18 match.

Local archive SHA-256: 
1dc36c9b1c9bdfae9a7501c4fc395b22716bb0ae8f022ae8400223628d83575c

The existing GitHub BugTracker_Final.zip is retained unchanged. It is a different-sized archive and was not downloaded or compared, so this record does not claim identical archive contents.

Only Java source and the original scripts were imported. Compiled .class files, out/, bundled JDK files, and redundant ZIPs were excluded.

## Imported file hashes

| Path | SHA-256 |
| --- | --- |
| build.bat | a2cd4b10428d4f9521f7615a58e0354184bf2aace9665e7123fa7ae3ec2f459d |
| run.bat | e896285a8df34c57f40cdeab5abeb424eb6f14a77b415479dc672a44eca36b1f |
| src/app/AppContext.java | 77f57967e881fcb04a5ba48fa480e9191edd65e197dca14374260f43bed5bd98 |
| src/Main.java | 7e3047346f1c09d7405147fd0d823dfa8f6ec94e05cd668f0bdee4ac93d6c652 |
| src/model/Bug.java | c0178789879d553456f53834b2232091bedc89203143108829e26a0ff23cf89b |
| src/model/User.java | d419db5395b97e90bffe1d394fd97b153242aa17b97ba719f1dcb8d428839956 |
| src/repository/BugRepository.java | 3bfd4d71f1c4b31c4ebf7ea4431a4f78dc2e513711fe7d630eb201d58abf1887 |
| src/repository/UserRepository.java | beff779c6d980f89312481a459ecff23a43e1b400171267ec8715ba0b6612fe6 |
| src/service/AssignmentService.java | 96e7e9f10441625c2343ba6f54e578a0a28d3b6d33b76fb2b0e81905a4b95b9d |
| src/service/AuthService.java | 25874634045edcbc4c5815e4c7c118e1585781fc2ba8baf407539ce487a1309f |
| src/service/BugService.java | cde49e2bcef9d4bc52b0d5632a7b853279053351153cf332782bb6d79d7d4573 |
| src/ui/AdminFrame.java | b700aea26a0cc3ca546dba330992fe218b0e48ca5738d57d72c1630df95cc24f |
| src/ui/BaseFrame.java | e6383482ca049e1d0f44b95d6c4b92f829cfd863de7891c3aee0a4f02d22d005 |
| src/ui/BugTableModel.java | 4baeaa7372beb59775fcd73bc6204eaeb3953a06587ffaab8bbb4ecd57f758ea |
| src/ui/DeveloperFrame.java | 30de215f12f3a7f4b8a16b7ff3621f17b15bb0d89b861781a2d89c6bea073a5f |
| src/ui/LoginFrame.java | be4017de3c54d461d1ec67f7fdb0856856534d8d1c1434b88c2c02d90080fd04 |
| src/ui/ReporterFrame.java | 0ee11354f0322ec884106d33956b56aa53f95d7595e2b096eb1d2dda938aa2e2 |
| test.bat | f39b9a6902aed95e5d2a8001956ce3911aa1b2f5876b23e1ef21174544c78308 |
