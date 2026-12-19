// The Rust twin of Shapes.java: an enum with data, made in the loop and taken apart by match.
#![cfg_attr(bare, no_std)]
#[cfg(bare)]
include!("../bare.rs");

enum Shape { Circle { r: i32 }, Rect { w: i32, h: i32 }, Tri { b: i32, h: i32 } }

fn make(i: i32) -> Shape {
    match i % 3 { 0 => Shape::Circle { r: i & 15 }, 1 => Shape::Rect { w: i & 7, h: i & 31 }, _ => Shape::Tri { b: i & 63, h: i & 3 } }
}
fn area(s: &Shape) -> i64 {
    match *s { Shape::Circle { r } => 3 * r as i64 * r as i64, Shape::Rect { w, h } => w as i64 * h as i64, Shape::Tri { b, h } => b as i64 * h as i64 / 2 }
}
fn sides(s: &Shape) -> i32 { match s { Shape::Circle { .. } => 0, Shape::Rect { .. } => 4, Shape::Tri { .. } => 3 } }

#[no_mangle]
pub extern "C" fn shapes_sum(n: i32) -> i64 {
    let mut total = 0;
    for i in 0..n { let s = make(i); total += area(&s) + sides(&s) as i64; }
    total
}
