$ErrorActionPreference = "Stop"

Write-Host "============================================================"
Write-Host "Building Employee Management System (Plain Servlets + JDBC)"
Write-Host "============================================================"

$classesDir = "WebContent\WEB-INF\classes"
$buildDir = "build"

$jdkBin = $null
if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\javac.exe")) {
    $jdkBin = "$env:JAVA_HOME\bin"
} elseif (Test-Path "C:\Program Files\Java\jdk-25\bin\javac.exe") {
    $jdkBin = "C:\Program Files\Java\jdk-25\bin"
} else {
    $latestJdk = Get-ChildItem "C:\Program Files\Java\jdk-*" -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | Select-Object -First 1
    if ($latestJdk -and (Test-Path "$($latestJdk.FullName)\bin\javac.exe")) {
        $jdkBin = "$($latestJdk.FullName)\bin"
    }
}

$javacExe = if ($jdkBin) { "$jdkBin\javac.exe" } else { "javac" }
$jarExe = if ($jdkBin) { "$jdkBin\jar.exe" } else { "jar" }

$servletJar = $null
if (Test-Path "lib-compile\servlet-api.jar") {
    $servletJar = "lib-compile\servlet-api.jar"
} elseif (Test-Path "lib-compile\tomcat-embed-core-10.1.28.jar") {
    $servletJar = "lib-compile\tomcat-embed-core-10.1.28.jar"
} elseif ($env:CATALINA_HOME -and (Test-Path "$env:CATALINA_HOME\lib\servlet-api.jar")) {
    $servletJar = "$env:CATALINA_HOME\lib\servlet-api.jar"
}

if (-not $servletJar) {
    throw "Servlet API JAR not found. Copy Tomcat 10.1's lib\servlet-api.jar into lib-compile\."
}

New-Item -ItemType Directory -Force -Path $classesDir, $buildDir | Out-Null

$javaFiles = Get-ChildItem -Path "src" -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }
Write-Host "Compiling $($javaFiles.Count) Java source file(s) using $javacExe..."
& $javacExe -encoding UTF-8 -cp "$servletJar;WebContent\WEB-INF\lib\*" -d $classesDir $javaFiles
if ($LASTEXITCODE -ne 0) {
    throw "javac compilation failed."
}

Copy-Item -Path "src\db.properties" -Destination "$classesDir\db.properties" -Force

Write-Host "Packaging WAR archive at $buildDir\ems.war..."
& $jarExe -cf "$buildDir\ems.war" -C "WebContent" .
if ($LASTEXITCODE -ne 0) {
    throw "WAR packaging failed."
}

Write-Host "[SUCCESS] Build complete: $buildDir\ems.war"
