// The Rust twin of Hello.java, as one would write it.
fn primes(n: i32) -> i32 { (2..n).filter(|&i| (2..).take_while(|&j| j as i64 * j as i64 <= i as i64).all(|j| i % j != 0)).count() as i32 }
fn main() { println!("hello {}", primes(100000)); }
