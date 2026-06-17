# fand-viaversion

External Fand server plugin that provides ViaVersion protocol compatibility.

Build:

```powershell
..\\Fand\\gradlew.bat --project-dir ..\\Fand --no-daemon '-Dorg.gradle.workers.max=1' :fand-api:jar
.\\gradlew.bat --no-daemon '-Dorg.gradle.workers.max=1' jar
```

Install `build/libs/fand-viaversion-0.1.0-SNAPSHOT.jar` into the Fand `plugins/`
directory.
