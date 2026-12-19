#!/usr/bin/env bash
# Builds every benchmark with j2llvm, C and Rust, prints sizes and build times, and times them. Windows x64, in Git Bash, from the project folder,
# after mvn package. Needs clang and rustc with the target x86_64-pc-windows-gnullvm; both link through llvm-mingw.
#   CC, RUSTC     the compilers (default clang, rustc)
#   INTEROP       teavm-interop.jar, for the names Address, @Export and @Import (default: the one Maven fetched)
#   ROUNDS        how often each loop of 20,000,000 turns runs (default 100; the colour kernel 3 and 20 times that)
set -euo pipefail
cd "$(dirname "$0")"; CC=${CC:-clang}; RUSTC=${RUSTC:-rustc}; ROUNDS=${ROUNDS:-100}
win() { cygpath -w "$1"; }
INTEROP=${INTEROP:-$HOME/.m2/repository/org/teavm/teavm-interop/0.17.0/teavm-interop-0.17.0.jar}; interop=$(win "$INTEROP")
out=../target/bench; rm -rf "$out"; mkdir -p "$out"; jar=$(win "$(ls ../target/j2llvm-*-all.jar)")
ms() { echo $(( ($(date +%s%N) - $1) / 1000000 )); }
built() { printf '%-28s %8s bytes %6s ms\n' "$1" "$(wc -c < "$out/$2")" "$3"; }
rust() { "$RUSTC" --edition 2021 --target x86_64-pc-windows-gnullvm -C opt-level=3 -C panic=abort -C strip=symbols "$@"; }

for p in shapes functions colour; do
	mkdir -p "$out/$p"; javac -cp "$interop" -d "$(win "$out/$p")" $p/*.java
	for flags in "" _native; do
		j="-O 2"; c="-O2"; r=""; if [ -n "$flags" ]; then [ $p = colour ] || continue; j="-O 3 --cpu native"; c="-O3 -march=native"; r="-C target-cpu=native"; fi
		t=$(date +%s%N); java -jar "$jar" "$(win "$out/$p")" -o "$(win "$out/${p}_j2llvm$flags.dll")" $j; built "$p$flags j2llvm" ${p}_j2llvm$flags.dll $(ms $t)
		t=$(date +%s%N); "$CC" $c -shared -s -o "$out/${p}_c$flags.dll" $p/$p.c; built "$p$flags C" ${p}_c$flags.dll $(ms $t)
		t=$(date +%s%N); rust --crate-type cdylib $r -o "$out/${p}_rust$flags.dll" $p/$p.rs; built "$p$flags Rust" ${p}_rust$flags.dll $(ms $t)
	done
	"$CC" -O2 -shared -s -nostdlib -Wl,-e,DllMain -o "$out/${p}_c_bare.dll" $p/$p.c bare.c; built "$p C, no runtime" ${p}_c_bare.dll -
	if rust --crate-type cdylib --cfg bare -C link-args="-nostdlib -Wl,-e,DllMain" -o "$out/${p}_rust_bare.dll" $p/$p.rs 2> "$out/${p}_rust_bare.log"; then built "$p Rust, no_std" ${p}_rust_bare.dll -; else echo "$p Rust, no_std: did not link, see $out/${p}_rust_bare.log"; fi
done
mkdir -p "$out/hello"; javac -cp "$interop" -d "$(win "$out/hello")" hello/Hello.java
java -jar "$jar" "$(win "$out/hello")" -o "$(win "$out/hello_j2llvm.exe")" --entry start; "$CC" -O2 -s -o "$out/hello_c.exe" hello/hello.c; rust -o "$out/hello_rust.exe" hello/hello.rs
for k in j2llvm c rust; do built "hello $k, says $("$out/hello_$k.exe")" hello_$k.exe -; done

javac -cp "$(win "$out/shapes");$(win "$out/functions");$interop" -d "$(win "$out")" Bench.java
java --enable-native-access=ALL-UNNAMED -cp "$(win "$out");$(win "$out/shapes");$(win "$out/functions")" Bench "$(win "$out")" "$ROUNDS"
