// For a C library without the C runtime: the one function Windows calls when it loads a library.
int __stdcall DllMain(void* module, unsigned why, void* reserved) { return 1; }
