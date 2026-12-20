/*
 *  Copyright 2014 Alexey Andreev.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *
 *  From TeaVM's class library (org.teavm.classlib.java.util.TAbstractMap). Changed for j2llvm's tjdk, 2026: the JDK's own interfaces, and shorter.
 */
package tjdk.java.util;

import java.util.*;

public abstract class TAbstractMap<K, V> implements Map<K, V> {
	protected TAbstractMap() { }

	private Map.Entry<K, V> find(Object k) { for (var e : entrySet()) if (Objects.equals(k, e.getKey())) return e; return null; }
	@Override public int size() { return entrySet().size(); }
	@Override public boolean isEmpty() { return size() == 0; }
	@Override public V get(Object k) { var e = find(k); return e == null ? null : e.getValue(); }
	@Override public boolean containsKey(Object k) { return find(k) != null; }
	@Override public boolean containsValue(Object v) { for (var e : entrySet()) if (Objects.equals(v, e.getValue())) return true; return false; }
	@Override public V put(K k, V v) { throw new UnsupportedOperationException(); }
	@Override public V remove(Object k) { for (var i = entrySet().iterator(); i.hasNext(); ) { var e = i.next(); if (Objects.equals(k, e.getKey())) { var v = e.getValue(); i.remove(); return v; } } return null; }
	@Override public void putAll(Map<? extends K, ? extends V> m) { for (var e : m.entrySet()) put(e.getKey(), e.getValue()); }
	@Override public void clear() { entrySet().clear(); }

	@Override public boolean equals(Object o) {
		if (o == this) return true; if (!(o instanceof Map<?, ?> m) || m.size() != size()) return false;
		for (var e : entrySet()) if (!Objects.equals(e.getValue(), m.get(e.getKey())) || e.getValue() == null && !m.containsKey(e.getKey())) return false; return true;
	}
	@Override public int hashCode() { var h = 0; for (var e : entrySet()) h += e.hashCode(); return h; }
	@Override public String toString() {
		var i = entrySet().iterator(); if (!i.hasNext()) return "{}"; var s = new StringBuilder().append('{');
		while (true) { var e = i.next(); K k = e.getKey(); V v = e.getValue(); s.append(k == this ? "(this Map)" : String.valueOf(k)).append('=').append(v == this ? "(this Map)" : String.valueOf(v)); if (!i.hasNext()) return s.append('}').toString(); s.append(", "); }
	}
}
