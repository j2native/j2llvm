@echo off
rem Regenerates j2llvm.rt.Win and j2llvm.rt.Posix: the few system functions that this compiler's own runtime calls in a compiled program.
rem Made by jextract-teavm from the real headers; clang then checks every width and value again. Never type one by hand.
rem Set JEXTRACT_TEAVM (jextract-teavm.bat), LLVM_MINGW and ZIG_LIBC (lib\libc\include of zig, which ships glibc's headers), or put the "set" lines in local.cmd.
setlocal
if exist "%~dp0local.cmd" call "%~dp0local.cmd"
for %%v in (JEXTRACT_TEAVM LLVM_MINGW ZIG_LIBC) do if not defined %%v (echo gen-runtime: set %%v first, see the top of this file & exit /b 1)
set "OUT=%~dp0..\src\main\java"
pushd "%~dp0runtime"
call "%JEXTRACT_TEAVM%" rt-windows.h --symbols windows.symbols -I "%LLVM_MINGW%\include" --package j2llvm.rt --api-class Win --structs-class WinStructs -o "%OUT%" --verify-c "%TEMP%\j2llvm-win.c"
if errorlevel 1 (echo gen-runtime: windows FAILED & popd & exit /b 1)
"%LLVM_MINGW%\bin\clang" -fsyntax-only -w -I . "%TEMP%\j2llvm-win.c" || (echo gen-runtime: clang disagrees, windows & popd & exit /b 1)
set "INC=-I %ZIG_LIBC%\x86-linux-gnu -I %ZIG_LIBC%\generic-glibc -I %ZIG_LIBC%\x86-linux-any -I %ZIG_LIBC%\any-linux-any"
call "%JEXTRACT_TEAVM%" rt-linux.h --symbols linux.symbols --target x86_64-linux-gnu -D__GLIBC_MINOR__=39 %INC% --package j2llvm.rt --api-class Posix --structs-class PosixStructs -o "%OUT%" --verify-c "%TEMP%\j2llvm-linux.c"
if errorlevel 1 (echo gen-runtime: linux FAILED & popd & exit /b 1)
"%LLVM_MINGW%\bin\clang" --target=x86_64-linux-gnu -D__GLIBC_MINOR__=39 %INC% -fsyntax-only -w -I . "%TEMP%\j2llvm-linux.c" || (echo gen-runtime: clang disagrees, linux & popd & exit /b 1)
popd
powershell -NoProfile -Command "Get-ChildItem '%OUT%\j2llvm\rt\*.java' | ForEach-Object { $t = [IO.File]::ReadAllText($_); [IO.File]::WriteAllText($_, $t.Replace('org.teavm.interop', 'j2n')) }"
echo gen-runtime: OK
