@echo off
rem =====================================================================
rem  build.bat - compile proyek Kos Griya Asri dan membuat dist\KosGriyaAsri.jar
rem  Syarat: JDK 17+ (javac dan jar ada di PATH). Tanpa Maven/Gradle.
rem  Cara pakai: klik dua kali, atau dari terminal:  cd source  lalu  build.bat
rem =====================================================================
setlocal EnableDelayedExpansion

rem Pindah ke folder tempat build.bat berada (folder source\)
cd /d "%~dp0"

set "DIST=..\dist"
set "JAR_NAME=KosGriyaAsri.jar"
set "TMP_DIR=%TEMP%\kos_build_%RANDOM%"

where javac >nul 2>nul || (echo [GAGAL] javac tidak ditemukan. Pasang JDK dan tambahkan ke PATH. & goto :gagal)
where jar   >nul 2>nul || (echo [GAGAL] jar tidak ditemukan. Pasang JDK dan tambahkan ke PATH. & goto :gagal)

if not exist "lib\*.jar" (
    echo [GAGAL] Driver MySQL tidak ada di source\lib\. Lihat README.md.
    goto :gagal
)

echo [1/4] Membersihkan bin\ ...
if exist bin rmdir /s /q bin
mkdir bin
mkdir "%TMP_DIR%"

echo [2/4] Compile semua .java ...
rem Daftar file sumber ditulis ke file argumen (@file) dengan garis miring "/"
rem dan tanda kutip, supaya aman untuk path yang mengandung spasi.
set "SOURCES=%TMP_DIR%\sources.txt"
type nul > "%SOURCES%"
for /r src %%f in (*.java) do (
    set "P=%%f"
    echo "!P:\=/!">> "%SOURCES%"
)
javac -encoding UTF-8 -d bin -cp "lib/*" @"%SOURCES%"
if errorlevel 1 (
    echo [GAGAL] Compile error. Perbaiki error di atas lalu jalankan ulang.
    goto :gagal
)

echo [3/4] Membuat %DIST%\%JAR_NAME% ...
if not exist "%DIST%" mkdir "%DIST%"
if exist "%DIST%\lib" rmdir /s /q "%DIST%\lib"
mkdir "%DIST%\lib"

rem Class-Path di manifest berisi semua jar di lib\ (relatif terhadap lokasi jar).
set "CP="
for %%j in (lib\*.jar) do (
    set "CP=!CP! lib/%%~nxj"
    copy /y "%%j" "%DIST%\lib\" >nul
)
set "MANIFEST=%TMP_DIR%\manifest.txt"
> "%MANIFEST%" echo Main-Class: kos.Main
>> "%MANIFEST%" echo Class-Path:%CP%

if exist "%DIST%\%JAR_NAME%" del /q "%DIST%\%JAR_NAME%"
jar --create --file "%DIST%\%JAR_NAME%" --manifest "%MANIFEST%" -C bin .
if errorlevel 1 (
    echo [GAGAL] Pembuatan jar gagal.
    goto :gagal
)

echo [4/4] Selesai.
echo.
echo   Hasil : dist\%JAR_NAME%  (driver disalin ke dist\lib\)
echo   Jalankan: java -jar dist\%JAR_NAME%
echo   Pastikan config\db.properties sudah ada (salin dari config\db.properties.example).
rmdir /s /q "%TMP_DIR%" 2>nul
endlocal
exit /b 0

:gagal
if defined TMP_DIR rmdir /s /q "%TMP_DIR%" 2>nul
endlocal
pause
exit /b 1
