#!/usr/bin/env bash
# Do the tests notice a wrong compiler? Each line below breaks one thing in the sources; the tests must fail for every one.
# A mutant that survives names a hole in the tests. Run from the project folder, with nothing uncommitted under src/main.
# ONLY=<regular expression> takes the lines that match it.
set -u
mutants=$(cat <<'M'
Arith.java|63 : 31|63 : 63|shift counts of int are not masked to 5 bits
Arith.java|"USHR" -> shift("lshr"|"USHR" -> shift("ashr"|unsigned shift keeps the sign
Arith.java|nan ? "olt" : "ult"|nan ? "olt" : "olt"|NaN in a < comparison
Arith.java|nan ? "ugt" : "ogt"|nan ? "ogt" : "ogt"|NaN in a > comparison
Arith.java|"zext i16 " + let("trunc i32 "|"sext i16 " + let("trunc i32 "|char is signed
Arith.java|"select i1 " + minus + ", " + t.ll + " " + neg|"select i1 " + minus + ", " + t.ll + " " + q|MIN_VALUE / -1
Emit.java|detach(k, changing(t));||an object replaced while it waits on the stack
Values.java|t.size); push(t, b); } else|t.size); push(t, place); } else|part of a changing object is lent, not copied
Values.java|if (w.changing(k)) {|if (false) {|fields of a new object are not zero
Calls.java|need(let("icmp ne ptr " + f + ", null")|need("true"|a call through a pointer to nothing
Calls.java|else { push(r, let(call)); narrowed(d.returnType()); }|else push(r, let(call));|the upper bits of a small result from C
Calls.java|args[k] = v.t().ll + " " + v.v(); }|args[args.length - 1 - k] = v.t().ll + " " + v.v(); }|arguments through a pointer, in order
Fn.java|if (a.contains(v) && !n.equals("SWAP"))|if (false)|an object that can change, under two names in one expression
Statics.java|return nameOnly(name);|throw new ClassNotFoundException(name);|a table in a class with an Address
Switches.java|icmp sle i32 " + from|icmp slt i32 " + from|a guard that says no starts at the wrong case
Switches.java|fcmp uno|fcmp one|NaN is not equal to itself in a record
Switches.java|let("mul i32 " + r + ", 31")|let("mul i32 " + r + ", 33")|record hash
Build.java|case "z" -> "optsize minsize"|case "z" -> ""|-O z is not a level of its own
Data.java|e.ordinal()));|0));|every constant is the first
Layout.java|.max(r, (end|.min(r, (end|room for the largest object
Compiler.java|"zext " : "sext ") + s + " %p"|"sext " : "sext ") + s + " %p"|a char from C
Calls.java|"max", "smax"|"max", "umax"|Math.max
Calls.java|"min", "minimum"|"min", "maximum"|Math.min of floats
Statics.java|bad.put(c, why);|bad.put(c, "");|start-up code that fails or has effects
Emit.java|if (a == Kind.POINTER && b != a)|if (false)|an Address taken for an object
Compiler.java|callbacks.put(t.key(), t); need(t, by);|callbacks.putIfAbsent("", t); need(t, by);|a method that C calls back gets no function of its own
Data.java|return s == s.intern() ?|return true ?|a string made while compiling is taken for a literal
../tjdk/java/lang/TTables.java|% step == 0|% step >= 0|runs of letters that change case
../tjdk/java/lang/TString.java|if (a == null ¦¦ b == null) return false;||a null string in a record
../tjdk/java/lang/TString.java|h = 31 * h|h = 33 * h|the hash of a string
../j2n/Names.java|if (tag == 5 ¦¦ tag == 6) i++;||a class with TeaVM's names that holds a long
rt/Remainder.java|ea > 0 ?|ea >= 0 ?|a remainder that is very small
rt/Memory.java|i = n;|i = n - 1;|memmove loses a byte
M
)
cp -r src/main target/main-before; survived=0
while IFS='|' read -r file from to what; do
	[[ "$file|$what" =~ ${ONLY:-.} ]] || continue
	from=${from//¦/|}; to=${to//¦/|}          # ¦ stands for | in the code
	f="src/main/java/j2llvm/$file"
	FROM="$from" TO="$to" perl -0pi -e 's/\Q$ENV{FROM}\E/$ENV{TO}/' "$f"
	if cmp -s "$f" "target/main-before/java/j2llvm/$file"; then echo "NOT APPLIED  $what"; continue; fi
	if timeout 600 mvn -q -o test -Dprograms=6 -Dsurefire.skipAfterFailureCount=1 > target/mutant.log 2>&1; then echo "SURVIVED     $what"; survived=$((survived + 1)); elif grep -q 'COMPILATION ERROR' target/mutant.log; then echo "NOT JAVA     $what"; else echo "noticed      $what"; fi
	cp "target/main-before/java/j2llvm/$file" "$f"
done <<< "$mutants"
rm -rf target/main-before hs_err_pid*; echo "$survived survived"
