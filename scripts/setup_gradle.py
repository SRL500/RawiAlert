import os
import sys
import urllib.request
import zipfile
import shutil

GRADLE_DIR = r"C:\Users\Shree\.gradle-dist"
ZIP_PATH = os.path.join(GRADLE_DIR, "gradle-8.9-bin.zip")
TARGET_DIR = os.path.join(GRADLE_DIR, "gradle-8.9")
URL = "https://services.gradle.org/distributions/gradle-8.9-bin.zip"

os.makedirs(GRADLE_DIR, exist_ok=True)

if not os.path.exists(TARGET_DIR):
    print(f"Downloading Gradle 8.9 from {URL} to {ZIP_PATH}...")
    headers = {'User-Agent': 'Mozilla/5.0'}
    req = urllib.request.Request(URL, headers=headers)
    
    with urllib.request.urlopen(req) as response, open(ZIP_PATH, 'wb') as out_file:
        total_size = int(response.info().get('Content-Length', -1))
        downloaded = 0
        block_size = 1024 * 1024  # 1MB chunks
        
        while True:
            buffer = response.read(block_size)
            if not buffer:
                break
            downloaded += len(buffer)
            out_file.write(buffer)
            if total_size > 0:
                percent = (downloaded / total_size) * 100
                print(f"Downloaded {downloaded / (1024*1024):.1f}MB ({percent:.1f}%)", end='\r')
    
    print("\nDownload complete. Extracting...")
    with zipfile.ZipFile(ZIP_PATH, 'r') as zip_ref:
        zip_ref.extractall(GRADLE_DIR)
    
    if os.path.exists(ZIP_PATH):
        os.remove(ZIP_PATH)
    print(f"Gradle 8.9 installed at {TARGET_DIR}")

# Copy gradlew, gradlew.bat, and gradle-wrapper.jar to android/
wrapper_jar_src = None
for root, dirs, files in os.walk(TARGET_DIR):
    if "gradle-wrapper.jar" in files:
        wrapper_jar_src = os.path.join(root, "gradle-wrapper.jar")
        break

android_dir = r"c:\Users\Shree\Desktop\RawiAlert\android"
wrapper_dest_dir = os.path.join(android_dir, "gradle", "wrapper")
os.makedirs(wrapper_dest_dir, exist_ok=True)

if wrapper_jar_src:
    shutil.copy2(wrapper_jar_src, os.path.join(wrapper_dest_dir, "gradle-wrapper.jar"))
    print(f"Copied wrapper jar to {wrapper_dest_dir}")

# Create standard gradlew.bat if missing
gradlew_bat_path = os.path.join(android_dir, "gradlew.bat")
if not os.path.exists(gradlew_bat_path):
    # We can invoke gradle directly or create wrapper batch script
    # Let's write the standard gradlew.bat wrapper script
    with open(gradlew_bat_path, "w", encoding="utf-8") as f:
        f.write(r"""@rem
@rem Copyright 2015 the original author or authors.
@rem
@if "%DEBUG%"=="" @echo off
@rem ##########################################################################
@rem
@rem  Gradle startup script for Windows
@rem
@rem ##########################################################################

@rem Set local scope for the variables with windows NT shell
if "%OS%"=="Windows_NT" setlocal

set DIRNAME=%~dp0
if "%DIRNAME%"=="" set DIRNAME=.
set APP_BASE_NAME=%~n0
set APP_HOME=%DIRNAME%

@rem Resolve any "." and ".." in APP_HOME to make it shorter.
for %%i in ("%APP_HOME%") do set APP_HOME=%%~fi

@rem Add default JVM options here. You can also use JAVA_OPTS and GRADLE_OPTS to pass JVM options to this script.
set DEFAULT_JVM_OPTS="-Xmx64m" "-Xms64m"

@rem Find java.exe
if defined JAVA_HOME goto findJavaFromJavaHome

set JAVA_EXE=java.exe
%JAVA_EXE% -version >NUL 2>&1
if %ERRORLEVEL% equ 0 goto execute

echo.
echo ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.
echo.
echo Please set the JAVA_HOME variable in your environment to match the
echo location of your Java installation.

goto fail

:findJavaFromJavaHome
set JAVA_HOME=%JAVA_HOME:"=%
set JAVA_EXE=%JAVA_HOME%/bin/java.exe

if exist "%JAVA_EXE%" goto execute

echo.
echo ERROR: JAVA_HOME is set to an invalid directory: %JAVA_HOME%
echo.
echo Please set the JAVA_HOME variable in your environment to match the
echo location of your Java installation.

goto fail

:execute
@rem Setup the command line

set CLASSPATH=%APP_HOME%\gradle\wrapper\gradle-wrapper.jar

@rem Execute Gradle
"%JAVA_EXE%" %DEFAULT_JVM_OPTS% %JAVA_OPTS% %GRADLE_OPTS% "-Dorg.gradle.appname=%APP_BASE_NAME%" -classpath "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*

:end
@rem End local scope for the variables with windows NT shell
if %ERRORLEVEL% equ 0 goto mainEnd

:fail
rem Set variable GRADLE_EXIT_CONSOLE if you need the _script_ return code instead of
rem the _cmd.exe /c_ return code!
set EXIT_CODE=%ERRORLEVEL%
if %EXIT_CODE% equ 0 set EXIT_CODE=1
if defined GRADLE_EXIT_CONSOLE exit %EXIT_CODE%
exit /b %EXIT_CODE%

:mainEnd
if "%OS%"=="Windows_NT" endlocal

:omega
""")
    print("Created gradlew.bat")

print("Gradle setup complete.")
