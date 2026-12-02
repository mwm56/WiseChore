# WiseChore

**Author:** MARK MONKE
**Course project:** CS 319 Sprint 2

WiseChore helps roommates share recurring chores fairly. Users can add
chores, see which are overdue, mark a chore done so it rotates to the
next roommate, and view a fairness summary of completed chores.

## Technologies
- Java (plain JDK for the app itself)
- JUnit 5 (console launcher jar, tests only)
- Text-file storage (`data/chores.txt`, `data/logs.txt`)

## Prerequisites
- JDK 17 or newer (developed on JDK 21). Check with: `javac -version`

## Installation
No dependencies to install. Clone the repository and open a terminal in
the project's root folder (the one containing this README).

## Configuration
None required. Saved data goes in a `data/` folder, created
automatically in the folder you run the app from. To use a different
folder, pass it as an argument (see below).

## Running the application
From the project root folder:

```bash
mkdir out
javac -d out $(find src/main -name "*.java")
java -cp out com.wisechore.Main
```

On Windows (PowerShell):

```powershell
mkdir out
javac -d out (Get-ChildItem -Recurse src/main -Filter *.java).FullName
java -cp out com.wisechore.Main
```

You should see a menu starting with `=== WiseChore ===`.

## Trying the Sprint 1 and Sprint 2 functionality
1. Choose **1** and add a chore: name `Take out trash`, frequency `2`,
   roommates `Alex, Sam, Jordan`, first due date a past date such as `2020-01-01`.
2. Choose **2**. The chore shows as **OVERDUE**, assigned to Alex.
3. Choose **3**, enter `1`. It is now assigned to Sam with a new due date.
4. Choose **4**. The fairness summary shows Alex with 1 completed chore
   and a 100.0% share.
5. Choose **5** to exit, then run the app again and choose **2**.
   The chore and its new assignee are still there.
6. Try invalid input in option 1 (empty name, no roommates, duplicate
   roommate, bad date) and confirm an error message appears.

## Running the automated tests
The tests use JUnit 5. Download the console launcher jar once into a
`lib` folder (it is git-ignored). On Windows (PowerShell), from the
project root folder:

```powershell
mkdir lib -Force
Invoke-WebRequest -Uri "https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/junit-platform-console-standalone-1.10.2.jar" -OutFile lib/junit-console.jar
javac -d out (Get-ChildItem -Recurse src/main -Filter *.java).FullName
javac -cp "out;lib/junit-console.jar" -d out (Get-ChildItem -Recurse src/test -Filter *.java).FullName
java -jar lib/junit-console.jar execute --class-path out --scan-class-path --disable-ansi-colors
```

Expect `10 tests successful` and `0 tests failed`.

## Architecture (SOLID)
- `models/` hold data only.
- `repositories/ChoreRepository` is an interface. `FileChoreRepository`
  (used now) and `InMemoryChoreRepository` both implement it; switching
  storage is a one-line change in `Main`.
- `services/` each own one rule: `ChoreService` (creating and listing
  chores), `ChoreValidator` (validation rules, Single Responsibility),
  `RotationService` (mark done and rotate), `OverdueService` (overdue
  detection), `FairnessService` (completion counts and shares).
- Services receive their dependencies through the constructor, for
  example `ChoreService` receives its repository and validator
  (Dependency Inversion), so tests can supply an in-memory repository.
- `ConsoleApp` handles only input and output.

## Known limitations
- Console interface only; no web UI yet.
- Editing/deleting chores and a chore history view are not implemented.
- Fairness summary counts only roommates who have completed a chore;
  a roommate with zero completions is not listed.
- The bad-date check lives in `ConsoleApp` and is checked manually,
  not by an automated test.
- A chore is marked overdue only when the app checks (on view / mark done).
- Monthly frequency is treated as 30 days.
- Names cannot contain the `|` character (used in the data file).
