// The Rust twin of Functions.java: an enum whose variants act, and closures that capture and wrap each other.
#![cfg_attr(bare, no_std)]
#[cfg(bare)]
include!("../bare.rs");

#[derive(Clone, Copy)]
enum Op { Add, Sub, Xor, Max }
static OPS: [Op; 4] = [Op::Add, Op::Sub, Op::Xor, Op::Max];

struct Step { op: Op, by: i32 }
impl Step {
    fn run(&self, v: i32) -> i32 { match self.op { Op::Add => v.wrapping_add(self.by), Op::Sub => v.wrapping_sub(self.by), Op::Xor => v ^ self.by, Op::Max => v.max(self.by) } }
}

#[no_mangle]
pub extern "C" fn steps(n: i32) -> i64 {
    let mut t = 0;
    for i in 0..n { let s = Step { op: OPS[(i & 3) as usize], by: i >> 2 & 63 }; t += s.run(i) as i64; }
    t
}

fn twice(f: impl Fn(i32) -> i32, k: i32) -> impl Fn(i32) -> i32 { move |x| f(f(x).wrapping_add(k)) }

#[no_mangle]
pub extern "C" fn wrapped(n: i32) -> i64 {
    let mut t = 0;
    for i in 0..n { let k = i & 7; let f = move |x: i32| x.wrapping_mul(3).wrapping_add(k); t += twice(f, i & 3)(i) as i64; }
    t
}
