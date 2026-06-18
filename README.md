# fand-viaversion

External Fand server plugin that provides ViaVersion protocol compatibility.

Build with a local Fand API jar:

```powershell
..\\Fand\\gradlew.bat --project-dir ..\\Fand --no-daemon '-Dorg.gradle.workers.max=1' :fand-api:jar
$env:FAND_API_JAR = "..\\Fand\\fand-api\\build\\libs\\fand-api-0.1.0-SNAPSHOT.jar"
.\\gradlew.bat --no-daemon '-Dorg.gradle.workers.max=1' jar
```

Install `build/libs/fand-viaversion-0.1.0-SNAPSHOT.jar` into the Fand `plugins/`
directory.
