#!/usr/bin/env bash
# Do the tests notice a wrong compiler? Each line below breaks one thing in the sources; the tests must fail for every one.
# A mutant that survives names a hole in the tests. Run from the folder of the compiler, in a copy of the project.
# ONLY=<regular expression> takes the lines that match it.
# Lines that begin with "linux:", "macos:" or "windows:" are only taken there.
# TESTS=<as for -Dtest> runs only those, PROGRAMS=<number> is how many random programs of each kind (default 6).
set -u
IFS= read -r -d '' mutants <<'M'          # and not $(cat <<...): the bash of macOS cannot read that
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
Calls.java|args[k] = given(d.parameterType(k), v); }|args[args.length - 1 - k] = given(d.parameterType(k), v); }|arguments through a pointer, in order
Fn.java|if (a.contains(v) && !n.equals("SWAP"))|if (false)|an object that can change, under two names in one expression
Statics.java|return nameOnly(name);|throw new ClassNotFoundException(name);|a table in a class with an Address
Switches.java|icmp sle i32 " + from|icmp slt i32 " + from|a guard that says no starts at the wrong case
Switches.java|fcmp uno|fcmp one|NaN is not equal to itself in a record
Switches.java|let("mul i32 " + r + ", 31")|let("mul i32 " + r + ", 33")|record hash
Build.java|case "z" -> "optsize minsize"|case "z" -> ""|-O z is not a level of its own
Data.java|e.ordinal()));|0));|every constant is the first
Layout.java|.max(r, (end|.min(r, (end|room for the largest object
Doors.java|"zext " : "sext ") + s + " %p"|"sext " : "sext ") + s + " %p"|a char from C
Builtins.java|"max", "smax"|"max", "umax"|Math.max
Builtins.java|"min", "minimum"|"min", "maximum"|Math.min of floats
Statics.java|bad.put(c, why);|bad.put(c, "");|start-up code that fails or has effects
Emit.java|if (a == Kind.POINTER && b != a)|if (false)|an Address taken for an object
Doors.java|callbacks.put(t.key(), t); c.need(t, by);|callbacks.putIfAbsent("", t); c.need(t, by);|a method that C calls back gets no function of its own
Data.java|return s == s.intern() ?|return true ?|a string made while compiling is taken for a literal
../tjdk/java/lang/TTables.java|% step == 0|% step >= 0|runs of letters that change case
../tjdk/java/lang/TString.java|if (a == null ¦¦ b == null) return false;||a null string in a record
../tjdk/java/lang/TString.java|h = 31 * h|h = 33 * h|the hash of a string
../../../../../j2n/src/main/java/j2n/Names.java|if (tag == 5 ¦¦ tag == 6) i++;||a class with TeaVM's names that holds a long
rt/Remainder.java|ea > 0 ?|ea >= 0 ?|a remainder that is very small
rt/Memory.java|i = n;|i = n - 1;|memmove loses a byte
Heaped.java|a.t().can.forEach(x -> c.flows.add(x + STORED, Set.of("yes")));||heap: an array that is written counts as fixed data
Heaped.java|if (k == TypeKind.REFERENCE) fitting(a, v);||heap: an object of the wrong class in an array
Heaped.java|void sure(Val o) { if (!o.t().fresh|void sure(Val o) { if (false|heap: reading through null is not noticed
Heaped.java|if (up != null) begin(up);||heap: a class starts before its parent
Heaped.java|ln("store i8 1, ptr " + flag); if (up|if (up|heap: start-up code runs at every use
Heaped.java|case "i8" -> 0; case "i16" -> 1;|case "i8" -> 0; case "i16" -> 0;|heap: room for an array of char
Raising.java|rest = new TreeSet<>(rest); rest.removeAll(taken);|rest = taken;|heap: what a handler did not take goes on as something else
Raising.java|if (!around.isEmpty() ¦¦ heard())|if (!around.isEmpty())|heap: a caller further up does not hear of an exception
Fn.java|inside.removeIf(h -> h.tryEnd().equals(t.label()));||heap: a handler also takes what happens after its try
Frames.java|c.flows.add(place(l, "l" + k), now.can);|c.flows.add(place(l, "l" + k), Set.of());|heap: the classes of a variable in a handler
Fn.java|if (w.heap && c.doors.entered(m) && c.late(m.owner())) begun(m.owner());||heap: C calls a class that has not started
Statics.java|{ alone(f); if|{ if|heap: start-up code that uses what another class changes
Image.java|still ? "internal constant " : "internal global "|true ? "internal constant " : "internal global "|heap: an object made while compiling cannot change
Image.java|var known = names.get(v); if (known != null) return known;|if (false) return null;|heap: one object made while compiling becomes two
Layout.java|int size(String c) { return (end(of(c)) + 7) / 8 * 8; }|int size(String c) { return (end(of(c)) + 3) / 8 * 8; }|heap: an object is four bytes too small
Switches.java|ln("store i32 -1, ptr " + r);|ln("store i32 0, ptr " + r);|heap: null in a pattern switch
Switches.java|virtual(World.OBJECT, "hashCode", MethodTypeDesc.of(ConstantDescs.CD_int), o);|push(Ty.I32, "1");|heap: the hash of an object in a record
Values.java|if (can.size() == t.can.size()) {|if (true) {|heap: a wrong cast goes through
rt/Heap.java|+ 7 & ~7L); a.putInt|& ~7L); a.putInt|heap: an array runs into the next object
rt/Heap.java|if (n < 0) throw new NegativeArraySizeException(String.valueOf(n));||heap: an array of less than nothing
../tjdk/java/lang/TRaise.java|from > size - n ¦¦ to > room - n|from > size - n|heap: arraycopy past the end of the target
../tjdk/java/util/THashMap.java|if (high == null) rows[e.hash & size - 1] = e; else high.next = e; high = e;|e.next = rows[e.hash & size - 1]; rows[e.hash & size - 1] = e;|tjdk: the order in a map that grew
../tjdk/java/util/THashMap.java|if (changes != seen) throw|if (false) throw|tjdk: a map that changes under a walk
../tjdk/java/util/TListSteps.java|last = -1; seen = list.modCount; }|last = -1; }|tjdk: a list after its iterator removed something
../tjdk/java/util/TArrays.java|order(a[k - 1], v, by) > 0|order(a[k - 1], v, by) >= 0|tjdk: a sort that does not keep equals in order
../tjdk/java/lang/TStringBuilder.java|TString.copy(room, i, room, i + k, n - i);||tjdk: insert overwrites
../tjdk/java/lang/TLong.java|v < (limit + d) / radix|v < limit / radix|tjdk: a number one too large is read
../tjdk/java/lang/TDecimals.java|near == 0 && (s & 1) == 0|near == 0|tjdk: a double half way between two decimals
../tjdk/java/lang/TTexts.java|if (limit == 0) while|while|tjdk: split with a limit
rt/Utf8.java|a == 0xE0 && b < 0xA0|false|bytes from C that are longer than they need to be
rt/Utf8.java|c >= 0xD800 && c < 0xE000 ? 0xFFFD : c|c|half a character from C
rt/Utf8.java|0xF00 >> n|0xE00 >> n|a character of two bytes
rt/SysWindows.java|return Args.all();|var a = Args.all(); if (a.length > 1) a[1] = a[0]; return a;|windows: the arguments of main
Linking.java|"-z", "defs"|"-z", "undefs"|a misspelt C function in a library for Linux
Linking.java|if (!Files.isRegularFile(out)) throw e;|if (true) throw e;|windows: a library that is in use while it is built again
ImportLibrary.java|putInt(at).putInt(at); at +=|putInt(at).putInt(at); at -=|windows: the second function of a library that is not here
Bindings.java|slot += TypeKind.from(m.desc().parameterType(i)).slotSize();|slot++;|the name of a parameter after a long
Bindings.java|e.getKey() + e.getValue().desc().descriptorString()|e.getKey()|bindings that were made with other types
Bindings.java|isPrimitive() ? "JAVA_"|isPrimitive() && !d.equals(ConstantDescs.CD_char) ? "JAVA_"|a char in the bindings
Bindings.java|(m.critical() ? "critical" : "function")|"function"|a critical method is called like any other
Bindings.java|(e.getValue().critical() ? " critical" : "")|""|bindings of a critical method with the library from before
Doors.java|if (seen.add(k)) next.add(k);|seen.add(k);|a critical method that comes to an address two calls further on
../../../../../j2n/src/main/java/j2n/Library.java|if (r.functions.find(mark(mark)).isEmpty())|if (false)|a library that was not made with its bindings
../../../../../j2n/src/main/java/j2n/Library.java|if (Files.exists(to) && Arrays.equals(Files.readAllBytes(to), all)) return to; var|if (Files.exists(to)) return to; var|a damaged copy of a library
Sources.java|if (exports(f)) r.add(f)|r.add(f)|javac is given the classes that call the library
Sources.java|l == StandardLocation.SOURCE_PATH && name.equals("module-info")|false|a project that is a Java module
Watch.java|used.get().isEmpty() ¦¦ used.get().contains(f)) return true;|true) return true;|a build for a file that does not belong to the library
Sources.java|program.add(in.readAllBytes()); taken.add(c);|program.add(in.readAllBytes());|what a library of Java exports is exported once more
../../../../../maven-plugin/src/main/java/j2llvm/maven/Settings.java|(several ? "-" + t.title() : "")|""|plugin: programs for two systems under one name
../../../../../maven-plugin/src/main/java/j2llvm/maven/DevMojo.java|places(), () -> used,|places(), () -> Set.of(),|plugin: a build for a file that does not belong to the library
Stub.java|if (!file.isEmpty() &&|if (false &&|the library that an @Import names
Stub.java|h = (h ^ high >>> 24) & ~high;|h = h & ~high;|linux: the version of a function of C is not found
Stub.java|return switch (n) {|if (true) return name; return switch (n) {|linux: a program with a place of its own for environ sees an empty one
Brought.java|(t.arm() ? 0 : 1)|(t.arm() ? 0 : 3)|linux: stat with the wrong number for its form
Stub.java|.filter(v -> !v.isEmpty()).distinct()|.filter(v -> false).distinct()|a program that says nothing of the versions it needs
Start.java|libraries.contains("ucrtbase.dll")|false|windows: C's library does not know that the program has a console
Start.java|l.startsWith("api-ms-win-crt-")|false|windows: the same, under its other names
Support.java|b.getInt(p + 12) != 0; p += 20|b.getInt(p + 12) != 0; p += 40|windows: every second library of a program is overlooked
Doors.java|m.desc().parameterCount() > 0 && !takes|false|a program that starts at a method with parameters
rt/SysLinux.java|p.add(16 + i|p.add(8 + i|linux: the program's name counts as an argument
rt/SysLinux.java|&& at.getByte() == '='|&& at.getByte() != 0|linux: a variable whose name only begins the same
rt/SysLinux.java|if (name.indexOf('=') >= 0) return null;||linux: a variable with = in its name
Start.java|c ? "  call void @exit(i32|false ? "  call void @exit(i32|linux: what C still holds back at the end is lost
Start.java|entry.takes() ? "i32 %n, ptr %all"|entry.takes() ? "i32 1, ptr %all"|linux: the number of arguments for a program without a heap
Dots.java|if (said >= 0) return said;||windows: the number of arguments before the dots of a C function that nobody knows
Dispatch.java|v.t().ll.equals("float") ? "double "|false ? "double "|windows: a float in the place of the dots
Build.java|if (!part) ir += begin(start);|ir += begin(start);|windows: an object file with the start of a library in it
Build.java|r.addAll(Support.missing(o));||windows: what an object file asks for that is linked too
Support.java|!library && (name|false && (name|a constructor in an object file for a program for Linux
Support.java|if (name.startsWith(".ctors") ¦¦ !library|if (!library|a constructor of the old kind in an object file for Linux
Support.java|if (name.startsWith(".ctors") ¦¦ name.startsWith(".CRT|if (name.startsWith(".CRT|a constructor in an object file for Windows
Start.java|f.equals(WRONG) ? "  %before|false ? "  %before|windows: C's library ends the process for a wrong argument
Support.java|names + i * 4|names|windows: the functions of a library that is given by its name
Linking.java|made.toString().replace(File.separatorChar, '/')|made.toString()|windows: the path of the build in a program for macOS
MacLibrary.java|file.contains("/") ? file|file.endsWith("/") ? file|the place of a library for macOS
MacLibrary.java|? C : Names.library(module, "macos")|? C : C|the library that an @Import names, for macOS
MacLibrary.java|.filter(known(t)::contains)|.filter(f -> false)|stat for macOS in its old form
Compiler.java|case "B" -> "i8 signext"; case "Z" -> "i8 zeroext"; case "S"|case "S"|macos: a byte on the stack
../../../../../j2n/src/main/java/j2n/Names.java|List.of(function + "$INODE64", function + "$1050", function)|List.of(function)|macos: stat on the JVM in its old form
rt/SysMac.java|p.add(8 + i * 8L)|p.add(i * 8L)|macos: the program's name counts as an argument
rt/SysMac.java|if (name.indexOf('=') >= 0) return null;||macos: a variable with = in its name
rt/SysMac.java|Mac.exit(code)|Here.trap()|macos: the end of a program
M
type timeout > /dev/null 2>&1 || timeout() { shift; "$@"; }          # macOS has none
mkdir -p target; survived=0; f=; trap '[ -n "$f" ] && cp target/mutant.before "$f"' EXIT
while IFS='|' read -r file from to what; do
	[[ -n "$file" && "$file|$what" =~ ${ONLY:-.} ]] || continue
	[[ "$what" == linux:* && "$(uname)" != Linux || "$what" == macos:* && "$(uname)" != Darwin || "$what" == windows:* && "$(uname)" =~ Linux|Darwin ]] && continue
	from=${from//¦/|}; to=${to//¦/|}          # ¦ stands for | in the code
	f="src/main/java/j2llvm/$file"; cp "$f" target/mutant.before
	FROM="$from" TO="$to" perl -0pi -e 's/\Q$ENV{FROM}\E/$ENV{TO}/' "$f"
	if cmp -s "$f" target/mutant.before; then echo "NOT APPLIED  $what"; continue; fi
	what_to_run=${TESTS:-}; where=compiler; [[ "$what" == plugin:* ]] && { where=maven-plugin; what_to_run=GoalsTest; }
	if timeout 600 mvn -q -o -f .. -pl $where -am test ${what_to_run:+-Dtest="$what_to_run" -Dsurefire.failIfNoSpecifiedTests=false} -Dprograms=${PROGRAMS:-6} -Dsurefire.skipAfterFailureCount=1 > target/mutant.log 2>&1; then echo "SURVIVED     $what"; survived=$((survived + 1)); elif grep -q 'COMPILATION ERROR' target/mutant.log; then echo "NOT JAVA     $what"; else echo "noticed      $what"; fi
	cp target/mutant.before "$f"
done <<< "$mutants"
f=; rm -f target/mutant.before hs_err_pid*; echo "$survived survived"
