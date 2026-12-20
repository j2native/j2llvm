package gpu;

import j2n.*;

/** Plain Java on the graphics card: Direct3D 11, which every Windows has, called without a line of C. Multiplies two matrices there and checks every number. */
public class Gpu {
	@Import(name = "D3D11CreateDevice", module = "d3d11") static native int createDevice(Address adapter, int driver, Address software, int flags, Address levels, int count, int sdk, Address device, Address level, Address context);
	@Import(name = "D3DCompile", module = "d3dcompiler_47") static native int compile(Address text, long size, Address name, Address defines, Address include, Address entry, Address target, int flags, int more, Address code, Address errors);
	@Import(name = "VirtualAlloc") static native Address allocate(Address at, long size, int how, int access);
	@Import(name = "QueryPerformanceCounter") static native int ticks(Address p);
	@Import(name = "QueryPerformanceFrequency") static native int frequency(Address p);

	// the shapes of the Direct3D methods used here; each is called through the object's own table of addresses
	static abstract class Get extends Function { abstract Address of(Address self); }
	static abstract class Query extends Function { abstract int call(Address self, Address id, Address out); }
	static abstract class GetAdapter extends Function { abstract int call(Address self, Address out); }
	static abstract class Create extends Function { abstract int call(Address self, Address what, Address how, Address out); }
	static abstract class CreateShader extends Function { abstract int call(Address self, Address code, long size, Address linkage, Address out); }
	static abstract class SetShader extends Function { abstract void call(Address self, Address shader, Address classes, int count); }
	static abstract class SetViews extends Function { abstract void call(Address self, int first, int count, Address views, Address counts); }
	static abstract class Dispatch extends Function { abstract void call(Address self, int x, int y, int z); }
	static abstract class Copy extends Function { abstract void call(Address self, Address to, Address from); }
	static abstract class Map extends Function { abstract int call(Address self, Address resource, int part, int how, int flags, Address out); }

	static Address method(Address object, int index) { return object.getAddress().add(index * 8).getAddress(); }
	static Address room(long size) { return allocate(Address.fromLong(0), size, 0x3000, 4); }
	static Address text(String s) { var p = room(s.length() + 1); for (int i = 0; i < s.length(); i++) p.add(i).putByte((byte) s.charAt(i)); return p; }
	static void check(int result, String what) { if (result < 0) throw new IllegalStateException(what + " failed"); }
	static Address NONE() { return Address.fromLong(0); }

	static final int N = 512;
	static final String SHADER = "RWStructuredBuffer<float> a : register(u0), b : register(u1), c : register(u2);\n"
		+ "[numthreads(8, 8, 1)] void main(uint3 at : SV_DispatchThreadID) {\n"
		+ "  float sum = 0; for (uint k = 0; k < 512; k++) sum += a[at.y * 512 + k] * b[k * 512 + at.x]; c[at.y * 512 + at.x] = sum; }\n";

	static Address buffer(Address device, Address data, boolean back) {
		var d = room(24); d.putInt(N * N * 4); d.add(4).putInt(back ? 3 : 0); d.add(8).putInt(back ? 0 : 0x80); d.add(12).putInt(back ? 0x20000 : 0); d.add(16).putInt(back ? 0 : 0x40); d.add(20).putInt(4);
		var first = room(16); first.putAddress(data); var out = room(8);
		check(((Create) (Object) method(device, 3)).call(device, d, back ? NONE() : first, out), "CreateBuffer");
		return out.getAddress();
	}
	static void view(Address device, Address buffer, Address out) { check(((Create) (Object) method(device, 8)).call(device, buffer, NONE(), out), "CreateUnorderedAccessView"); }
	static String card(Address device) {
		var id = room(16); id.putInt(0x54ec77fa); id.add(4).putInt(0x44e61377); id.add(8).putInt(0xfd88328c); id.add(12).putInt(0x4cc8445f);
		var out = room(8); check(((Query) (Object) method(device, 0)).call(device, id, out), "IDXGIDevice");
		var dxgi = out.getAddress(); check(((GetAdapter) (Object) method(dxgi, 7)).call(dxgi, out), "GetAdapter");
		var adapter = out.getAddress(); var d = room(512); check(((GetAdapter) (Object) method(adapter, 8)).call(adapter, d), "GetDesc");
		var name = new StringBuilder(); for (int i = 0; i < 128 && d.add(i * 2).getChar() != 0; i++) name.append(d.add(i * 2).getChar());
		return name.toString();
	}
	static long now() { var p = room(8); ticks(p); return p.getLong(); }

	public static void main(String[] args) {
		var out = room(8); var context = room(8);
		check(createDevice(NONE(), 1, NONE(), 0, NONE(), 0, 7, out, NONE(), context), "D3D11CreateDevice");
		var device = out.getAddress(); var gpu = context.getAddress();
		System.out.println(card(device));

		var source = text(SHADER); var blob = room(8); var errors = room(8);
		check(compile(source, SHADER.length(), NONE(), NONE(), NONE(), text("main"), text("cs_5_0"), 0, 0, blob, errors), "D3DCompile");
		var code = blob.getAddress(); var at = ((Get) (Object) method(code, 3)).of(code); var size = ((Get) (Object) method(code, 4)).of(code).toLong();
		check(((CreateShader) (Object) method(device, 18)).call(device, at, size, NONE(), out), "CreateComputeShader"); var shader = out.getAddress();

		Address a = room(N * N * 4), b = room(N * N * 4), zero = room(N * N * 4);
		for (int i = 0; i < N * N; i++) { a.add(i * 4).putFloat((i * 7 + i / 13) % 16); b.add(i * 4).putFloat((i * 5 + i / 11) % 16); }
		Address ga = buffer(device, a, false), gb = buffer(device, b, false), gc = buffer(device, zero, false), back = buffer(device, zero, true);
		var views = room(24); view(device, ga, views); view(device, gb, views.add(8)); view(device, gc, views.add(16));

		((SetShader) (Object) method(gpu, 69)).call(gpu, shader, NONE(), 0);
		((SetViews) (Object) method(gpu, 68)).call(gpu, 0, 3, views, NONE());
		var f = room(8); frequency(f); var mapped = room(16); long best = Long.MAX_VALUE;
		for (int round = 0; round < 20; round++) {
			var start = now();
			((Dispatch) (Object) method(gpu, 41)).call(gpu, N / 8, N / 8, 1);
			((Copy) (Object) method(gpu, 47)).call(gpu, back, gc);
			check(((Map) (Object) method(gpu, 14)).call(gpu, back, 0, 1, 0, mapped), "Map");
			best = Math.min(best, now() - start);
			if (round < 19) ((Unmap) (Object) method(gpu, 15)).call(gpu, back, 0);
		}
		var result = mapped.getAddress(); int wrong = 0; var start = now();
		for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
			float sum = 0; for (int k = 0; k < N; k++) sum += a.add((y * N + k) * 4).getFloat() * b.add((k * N + x) * 4).getFloat();
			if (sum != result.add((y * N + x) * 4).getFloat()) wrong++;
		}
		var cpu = now() - start;
		System.out.println(N * N + " numbers, " + wrong + " wrong");
		System.out.println("card " + best * 1000000 / f.getLong() + " us, the same loop on one core " + cpu * 1000000 / f.getLong() + " us");
	}
	static abstract class Unmap extends Function { abstract void call(Address self, Address resource, int part); }
}
