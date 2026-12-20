@echo off
rem Regenerates j2llvm.bind.LLVM from LLVM's own C headers with jextract. Never edit that class or type a native signature by hand:
rem add the name here and run this. Headers: llvm/include/llvm-c of the tag that Toolchain.java pins (llvmorg-23.1.8).
rem Set JEXTRACT (jextract.bat), LLVM_MINGW (the folder of llvm-mingw) and LLVM_C (the folder that holds llvm-c), or put the three
rem "set" lines in local.cmd beside this file.
setlocal
if exist "%~dp0local.cmd" call "%~dp0local.cmd"
for %%v in (JEXTRACT LLVM_MINGW LLVM_C) do if not defined %%v (echo gen-bindings: set %%v first, see the top of this file & exit /b 1)
set "HERE=%~dp0"
pushd "%~dp0"
(echo --target=x86_64-w64-mingw32& echo -I%LLVM_C:\=/%& echo -I%HERE:\=/%llvm-config& echo -I%LLVM_MINGW:\=/%/include)> compile_flags.txt
set "F="
for %%f in (LLVMContextCreate LLVMContextDispose LLVMCreateMemoryBufferWithMemoryRangeCopy LLVMParseIRInContext LLVMDisposeModule LLVMSetModuleDataLayout LLVMDisposeMessage LLVMGetBufferStart LLVMGetBufferSize LLVMDisposeMemoryBuffer LLVMGetErrorMessage LLVMPrintModuleToString LLVMGetTargetFromTriple LLVMGetHostCPUName LLVMGetHostCPUFeatures LLVMCreateTargetMachine LLVMDisposeTargetMachine LLVMCreateTargetDataLayout LLVMDisposeTargetData LLVMTargetMachineEmitToMemoryBuffer LLVMRunPasses LLVMCreatePassBuilderOptions LLVMDisposePassBuilderOptions LLVMPassBuilderOptionsSetLoopVectorization LLVMPassBuilderOptionsSetSLPVectorization LLVMPassBuilderOptionsSetLoopInterleaving LLVMPassBuilderOptionsSetLoopUnrolling LLVMInitializeX86TargetInfo LLVMInitializeX86Target LLVMInitializeX86TargetMC LLVMInitializeX86AsmPrinter LLVMInitializeX86AsmParser LLVMInitializeAArch64TargetInfo LLVMInitializeAArch64Target LLVMInitializeAArch64TargetMC LLVMInitializeAArch64AsmPrinter LLVMInitializeAArch64AsmParser) do call set "F=%%F%% --include-function %%f"
call "%JEXTRACT%" --output "%~dp0..\src\main\java" -t j2llvm.bind --header-class-name LLVM %F% ^
  --include-constant LLVMObjectFile --include-constant LLVMAssemblyFile --include-constant LLVMCodeGenLevelDefault ^
  --include-constant LLVMRelocPIC --include-constant LLVMCodeModelDefault llvm.h > "%TEMP%\j2llvm-bind.log" 2>&1
if errorlevel 1 (echo gen-bindings: FAILED & findstr /c:"error" "%TEMP%\j2llvm-bind.log" & popd & exit /b 1)
del compile_flags.txt
rem LLVM is opened by j2llvm.Llvm, and not through the class loader
powershell -NoProfile -Command "$f = '%~dp0..\src\main\java\j2llvm\bind\LLVM.java'; $t = [IO.File]::ReadAllText($f); $n = [regex]::Replace($t, 'SymbolLookup\.loaderLookup\(\)\s*\.or\(Linker\.nativeLinker\(\)\.defaultLookup\(\)\)', 'j2llvm.Llvm.functions()'); if ($n -eq $t) { exit 1 }; [IO.File]::WriteAllText($f, $n)"
if errorlevel 1 (echo gen-bindings: the lookup was not found & popd & exit /b 1)
popd
echo gen-bindings: OK
