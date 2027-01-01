# SIT Student Skills & Mentorship Directory (CS 2010 — Final Version)

Nuclear Engineering Group 1: Hundaol Amante Ketema, Firansi Mekonnen Kebede, Biniam Mesfin Teshager, Biniyam Tuji Tusu, Nahom Desalegn Tadesse.

Menu-driven Java console app **plus** an optional Swing GUI, with automated tests. No external
libraries or build tools — everything runs on the standard JDK. Needs JDK 11+ (tested on JDK 21).

## Compile and run

    cd MentorshipDirectory
    javac -d out src/*.java
    java -cp out Main          # console app (main demo path)
    java -cp out GuiLauncher   # optional Swing GUI (needs a display)
    java -cp out TestRunner    # automated test suite (exits non-zero on failure)

First run loads demo data (students S001-S004, mentors M001-M003, admin A001 with password
`admin123`). Everything is saved to `directory_data.txt` on exit and loaded again on start.
Delete that file to reset to the demo data. A `.bak` backup of the previous save is kept.

## What is new in the final version (the 6 progress-report items + both "unresolved" issues)

| Item | Where |
| --- | --- |
| Email format check (regex) | `Person.EMAIL_PATTERN`, enforced in `DirectoryManager.addPerson` |
| Limit of 3 open requests per student | `RequestManager.MAX_OPEN_REQUESTS_PER_STUDENT` |
| Mentor session history | `SessionManager.historyForMentor / historyText`, menu option 14 |
| Report export to a text file | `ReportGenerator.exportToFile`, inside admin area (option 15) |
| Administrator login | new `Administrator` class, SHA-256 hashed passwords, option 15 |
| Automated tests | new `TestRunner` (66 checks), menu option 19 or `java TestRunner` |
| Real system clock for expiry | `DirectoryManager` uses `LocalDate.now()` + test-only offset; no manual skip needed |
| Special characters `# , : ; \|` in names/topics | new V2 save format: fields are Base64-encoded; V1 files still load |
| ID character rule | IDs cannot contain `, ; : \|` (stored raw inside person and skill/endorsement lines); a file that is broken anyway is quarantined as `.corrupt-…` instead of being overwritten |

## Beyond-class constructs used (extra-point material for the presentation)

- **GUI**: a simple but tidy Swing front end in `GuiLauncher` built with plain components and a little effort, not a designer toolkit: one flat header banner in our template's petrol-and-orange colours, the action buttons grouped under small headings in a side panel, a zebra-striped people table and an activity log at the bottom — sharing the same engine and data file as the console. Run: `java -cp out GuiLauncher` (needs a display); dev extra: `java -cp out GuiLauncher --snapshot out.png` renders the window to a PNG.
- **Streams & lambdas**: `DirectoryManager`, `MatchEngine`, `ReportGenerator`, `SessionManager`, `RequestManager` use stream pipelines with `Collectors.groupingBy`, `Comparator.comparing`, etc.
- **Enums with behaviour**: `Badge` (thresholds + methods) and `RequestStatus` (`isOpen()`, description).
- **Default interface method**: `Matchable.canMentor` is shared by all matchers.
- **Optional**: `DirectoryManager.findById`, `Person.findSkillSafe`, `ifPresentOrElse` updates.
- **Cryptography**: `Administrator` stores only SHA-256 password hashes (`MessageDigest`), compared with `MessageDigest.isEqual`.
- **Regex**: email validation with a precompiled `java.util.regex.Pattern`.
- **Modern file I/O**: `java.nio.file` (`Files.newBufferedReader`, UTF-8, atomic move + `.bak` backup), `Files.writeString` for report export.
- **Base64 encoding**: `java.util.Base64` makes the save file safe for any characters.
- **Custom exception**: `FileHandler.PersistenceException` (checked) unifies save/load errors.
- **Modern collections**: `List.of`, `LinkedHashMap` FIFO waiting lists, `computeIfAbsent`.
- **Self-made test framework**: `TestRunner` prints PASS/FAIL per check and sets the exit code.

## Quick demo path (console, good for screenshots)

1. Option 6 as `S001`        -> ranked mentors with a match % and a score breakdown
2. Option 7 as `S001`        -> learning roadmap (prerequisites first, mentor per step)
3. Option 8 (S001 -> M001)   -> send request; option 9 as `M001` -> accept
4. Fill M001 (capacity 2) with a 2nd student, then request from a 3rd -> waiting list
5. Option 11, then 10        -> log a session (badge may upgrade), close it (waiting list advances)
6. Option 13 as `S004`       -> promoted from student to mentor
7. Option 14 as `M001`       -> mentor session history with average rating
8. Option 15 (`A001` / `admin123`) -> admin reports + export to a timestamped text file
9. Option 19                 -> 66 automated checks, should print ALL OK
10. Option 17 then any menu  -> skip days (testing only; expiry already runs on the real clock)

## Rules added after final testing

- Deleting a profile (console option 16) needs an admin login; the last admin cannot be deleted.
- Waiting students are served before new requests; a deleted ID with leftover history cannot be reused.
- A student must finish open requests before being promoted to mentor.
- A data file with an invalid record is kept as `.corrupt-…` instead of losing that record.
- Goals can be changed (console option 6, GUI "Set learning goal").
