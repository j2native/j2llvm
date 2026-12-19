// For a Rust library without its standard library: the function Windows calls when it loads a library, and an end for panics.
#[no_mangle]
pub extern "system" fn DllMain(_module: *mut u8, _why: u32, _reserved: *mut u8) -> i32 { 1 }
#[panic_handler]
fn panic(_: &core::panic::PanicInfo) -> ! { loop {} }
// Rust's ready-made core library asks for this name; it is never called.
#[no_mangle]
pub extern "C" fn rust_eh_personality() {}
