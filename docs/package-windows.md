# Windows Packaging

## Run From Source

Use the local Maven repository configured on this machine:

```powershell
mvn "-Dmaven.repo.local=D:\maven\repository" package
java -jar target\countOneDay-1.0-SNAPSHOT.jar
```

You can also double-click `run-key-count.bat` after `mvn package` succeeds.

If Maven reports a plugin resolution error, check whether the required Maven plugin jar exists in `D:\maven\repository`. This project should not download dependencies automatically on this machine.

## Build An EXE

After the shaded jar is built, use JDK 21 and WiX. This command uses the tools by absolute path and only changes `PATH` inside the current PowerShell process:

```powershell
$env:PATH="C:\Program Files (x86)\WiX Toolset v3.14\bin;$env:PATH"
& "D:\noIn\jdk21\jdk-21.0.11\bin\jpackage.exe" --type exe --input target\jpackage-input --name KeyCount --main-jar countOneDay-1.0-SNAPSHOT.jar --main-class org.example.keycount.KeyCountApp --dest target\installer-exe --java-options "-Dfile.encoding=UTF-8" --win-menu --win-shortcut --win-dir-chooser --win-console
```

The generated installer is:

```text
target\installer-exe\KeyCount-1.0.exe
```

`jpackage` is available in modern JDKs such as JDK 17 or JDK 21. The project source remains Java 8 compatible, but packaging can use a newer JDK. The default Java 8 runtime and system environment variables do not need to be changed.

## Runtime Notes

- The app is intended for Windows 10/11.
- Closing or minimizing the window hides it to the system tray when the tray is available.
- CSV files are saved to the selected directory, defaulting to `Desktop\key-count`.
- The app records aggregate key names and counts only. It does not store typed text or key order.
