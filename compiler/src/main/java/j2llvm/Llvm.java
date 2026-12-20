package j2llvm;

import module java.base;
import static j2llvm.bind.LLVM.*;

/** LLVM, loaded into this JVM: program text in, object file out. */
public final class Llvm {
	private static SymbolLookup functions;

	/** Where the generated bindings find LLVM's functions. Not System.load: that ties a library to one class loader, and Maven may use this compiler from several. */
	public static SymbolLookup functions() { return functions; }
	private static SymbolLookup open(Path library) { return SymbolLookup.libraryLookup(library.toAbsolutePath(), Arena.global()); }
	static synchronized void load(Path libLLVM) {
		if (functions != null) return;
		if (libLLVM.toString().endsWith(".dll")) for (var first : List.of("libunwind.dll", "libc++.dll")) open(libLLVM.resolveSibling(first));          // Windows would look for them on the PATH, not beside LLVM
		functions = open(libLLVM);
		LLVMInitializeX86TargetInfo(); LLVMInitializeX86Target(); LLVMInitializeX86TargetMC(); LLVMInitializeX86AsmPrinter(); LLVMInitializeX86AsmParser();
		LLVMInitializeAArch64TargetInfo(); LLVMInitializeAArch64Target(); LLVMInitializeAArch64TargetMC(); LLVMInitializeAArch64AsmPrinter(); LLVMInitializeAArch64AsmParser();
	}

	/** Optimises and compiles. The result is an object file, or assembly text when asked for. */
	public static byte[] compile(Path libLLVM, String text, Target target, String cpu, String passes, boolean assembly) {
		load(libLLVM);
		try (var a = Arena.ofConfined()) {
			var error = a.allocate(C_POINTER); var out = a.allocate(C_POINTER); var triple = a.allocateFrom(target.triple);
			var context = LLVMContextCreate(); var ir = a.allocateFrom(text);
			if (LLVMParseIRInContext(context, LLVMCreateMemoryBufferWithMemoryRangeCopy(ir, ir.byteSize() - 1, a.allocateFrom("program")), out, error) != 0)
				throw new IllegalStateException("LLVM did not accept the program text: " + message(error));
			var module = out.get(C_POINTER, 0);
			if (LLVMGetTargetFromTriple(triple, out, error) != 0) throw new IllegalStateException(message(error));
			var machine = LLVMCreateTargetMachine(out.get(C_POINTER, 0), triple, cpu.equals("native") ? LLVMGetHostCPUName() : a.allocateFrom(cpu), cpu.equals("native") ? LLVMGetHostCPUFeatures() : a.allocateFrom(""), LLVMCodeGenLevelDefault(), LLVMRelocPIC(), LLVMCodeModelDefault());
			var layout = LLVMCreateTargetDataLayout(machine); LLVMSetModuleDataLayout(module, layout);
			var options = LLVMCreatePassBuilderOptions();
			LLVMPassBuilderOptionsSetLoopVectorization(options, 1);
			LLVMPassBuilderOptionsSetSLPVectorization(options, 1);
			LLVMPassBuilderOptionsSetLoopInterleaving(options, 1);
			LLVMPassBuilderOptionsSetLoopUnrolling(options, 1);
			try {
				var failed = LLVMRunPasses(module, a.allocateFrom(passes), machine, options);
				if (failed.address() != 0) throw new IllegalStateException(LLVMGetErrorMessage(failed).reinterpret(4096).getString(0));
				if (Boolean.getBoolean("j2llvm.optimised")) { var text2 = LLVMPrintModuleToString(module); System.err.println(text2.reinterpret(Long.MAX_VALUE).getString(0)); LLVMDisposeMessage(text2); }
				if (LLVMTargetMachineEmitToMemoryBuffer(machine, module, assembly ? LLVMAssemblyFile() : LLVMObjectFile(), error, out) != 0)
					throw new IllegalStateException(message(error));
				var buffer = out.get(C_POINTER, 0);
				var bytes = LLVMGetBufferStart(buffer).reinterpret(LLVMGetBufferSize(buffer)).toArray(ValueLayout.JAVA_BYTE);
				LLVMDisposeMemoryBuffer(buffer);
				return bytes;
			} finally { LLVMDisposePassBuilderOptions(options);
			LLVMDisposeTargetData(layout);
			LLVMDisposeTargetMachine(machine);
			LLVMDisposeModule(module);
			LLVMContextDispose(context);
			}
		}
	}
	private static String message(MemorySegment p) { return p.get(C_POINTER, 0).reinterpret(1 << 16).getString(0); }
}
