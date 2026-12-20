package j2llvm;

import module java.base;
import module java.net.http;

/** Reads single files out of a zip on a web server, without fetching the rest: the list at its end first, then the bytes of each file. */
final class RemoteZip {
	final HttpClient http; final URI uri; final Map<String, long[]> entries = new HashMap<>(); long length;          // name: place of its header, size packed, size, method

	RemoteZip(HttpClient http, URI uri) { this.http = http; this.uri = uri; }

	private ByteBuffer get(String range) throws IOException {
		IOException last = null;
		for (int i = 0; i < 4; i++) try {
			var r = http.send(HttpRequest.newBuilder(uri).header("Range", "bytes=" + range).header("User-Agent", "j2llvm").timeout(Duration.ofMinutes(20)).build(), HttpResponse.BodyHandlers.ofByteArray());
			if (r.statusCode() != 206) throw new IOException("the server answered " + r.statusCode() + " for " + uri);
			length = Long.parseLong(r.headers().firstValue("Content-Range").orElseThrow(() -> new IOException("no Content-Range from " + uri)).replaceAll(".*/", ""));
			return ByteBuffer.wrap(r.body()).order(ByteOrder.LITTLE_ENDIAN);
		} catch (IOException e) { last = e; } catch (InterruptedException e) { throw new InterruptedIOException(); }
		throw last;
	}

	private void list() throws IOException {
		get("0-0");
		var end = get(Math.max(0, length - 65557) + "-" + (length - 1));
		int at = end.limit() - 22; while (at >= 0 && end.getInt(at) != 0x06054b50) at--;
		if (at < 0) throw new IOException("not a zip: " + uri);
		long size = Integer.toUnsignedLong(end.getInt(at + 12)), start = Integer.toUnsignedLong(end.getInt(at + 16)); var b = get(start + "-" + (start + size - 1));
		for (int p = 0; p < b.limit() && b.getInt(p) == 0x02014b50; ) {
			int n = b.getShort(p + 28) & 0xFFFF;
			entries.put(StandardCharsets.UTF_8.decode(b.slice(p + 46, n)).toString(), new long[] { Integer.toUnsignedLong(b.getInt(p + 42)), Integer.toUnsignedLong(b.getInt(p + 20)), Integer.toUnsignedLong(b.getInt(p + 24)), b.getShort(p + 10) });
			p += 46 + n + (b.getShort(p + 30) & 0xFFFF) + (b.getShort(p + 32) & 0xFFFF);
		}
	}

	byte[] read(String name) throws IOException {
		if (entries.isEmpty()) list(); var e = entries.get(name); if (e == null) throw new IOException(name + " is not in " + uri);
		var head = get(e[0] + "-" + (e[0] + 29));
		var from = e[0] + 30 + (head.getShort(26) & 0xFFFF) + (head.getShort(28) & 0xFFFF);
		var packed = get(from + "-" + (from + e[1] - 1));
		if (e[3] == 0) return packed.array();
		var out = new byte[(int) e[2]];
		try (var i = new Inflater(true)) {
			i.setInput(packed);
			for (int n = 0; n < out.length; ) { var k = i.inflate(out, n, out.length - n); if (k == 0) throw new IOException(name + " is cut off"); n += k; }
		} catch (DataFormatException x) { throw new IOException(name + " is damaged", x); }
		return out;
	}
}
