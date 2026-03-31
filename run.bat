@echo off
echo ===================================================
echo  Compiling and Launching Parking System (App)
echo ===================================================

if not exist lib\mysql-connector-j-8.0.33.jar (
    echo Downloading MySQL JDBC Driver...
    mkdir lib 2>nul
    powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.0.33/mysql-connector-j-8.0.33.jar' -OutFile 'lib\mysql-connector-j-8.0.33.jar'"
)

echo Cleaning old files...
rmdir /s /q bin 2>nul
mkdir bin 2>nul

echo Compiling App.java...
javac -cp "lib\*" src\main\java\com\parking\App.java -d bin

if errorlevel 1 (
    echo Compilation Failed!
    pause
    exit /b
)

echo Starting the Desktop UI (in detached mode)...
start "" javaw -cp "bin;lib\*" com.parking.App

echo The UI has been launched securely in the background!
echo You can now safely close this black terminal window.
pause
