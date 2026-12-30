# Disaster Alert & Emergency Response System

A standalone Java Swing desktop application. It uses the Java standard library and stores its data in a local file. No database server, CSS, HTML, JavaScript or external libraries are required.

## Structure

```
src/org/disaster/
  Main.java             Application entry point
  Dashboard.java        Swing screens and forms
  Model.java            Java models, enums and account inheritance
  ResponseService.java Application workflows and validation
  FileStore.java        Local file persistence
  Passwords.java        Password hashing
test/org/disaster/
  SmokeTest.java        Workflow and persistence test
```

## Run in VS Code

1. Install a JDK version 17 or later and make sure `java -version` and `javac -version` work.
2. Open this folder in VS Code using File → Open Folder.
3. Open the integrated PowerShell terminal in this folder.
4. Compile and run with these commands.

```powershell
New-Item -ItemType Directory -Force out | Out-Null
javac -encoding UTF-8 -d out (Get-ChildItem src -Recurse -Filter *.java).FullName
java -cp out org.disaster.Main
```

The Java Extension Pack can also run `Main.java` directly.

## Demo accounts

| Account | Email | Password |
| --- | --- | --- |
| Resident | resident@demo.local | ResidentDemo2026! |
| Administrator | admin@demo.local | AdminDemo2026! |

Choose the matching account type in Sign in. Residents can register, report disasters, view alerts and shelters, request help and track their assignments. Administrators can review reports, broadcast and edit alerts, manage shelters, teams, directory entries and residents, update assignments and assistance requests, and view history and analytics.

## Data and limitations

The application creates `data/disaster.dat` relative to the working folder on first run. Keep a backup of this file to preserve your records. The demo is intended for one running instance at a time.

The alert broadcast and rescue progress are local simulations. The application does not contact emergency services or send SMS. Shelter and team entries are fictional examples. Verify directory numbers with local authorities before real use. Demo accounts are for testing only.

## Smoke test

```powershell
javac -encoding UTF-8 -cp out -d out test/org/disaster/SmokeTest.java
java -cp out org.disaster.SmokeTest
```
