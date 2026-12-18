package com.novarion.app.nv;

import android.net.Uri;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.22 vc32 (task 9): small reflection JSON mapper for the project editors' state objects.
 * Saves numbers, booleans, strings, Uris (as references — media are never copied), primitive arrays, nested NovarioN
 * objects and lists of them. Bitmaps and anything listed in {@code skip} are left out (re-loaded from their Uri on open).
 */
final class Nv132Json {
    private Nv132Json() {}

    static JSONObject to(Object o, Set<String> skip) throws Exception {
        JSONObject j = new JSONObject();
        if (o == null) return j;
        for (Class<?> k = o.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                int m = f.getModifiers();
                if (Modifier.isStatic(m) || Modifier.isTransient(m) || f.isSynthetic()) continue;
                if (skip != null && (skip.contains(f.getName()) || skip.contains(k.getSimpleName() + "." + f.getName()))) continue;
                f.setAccessible(true);
                Object v = f.get(o);
                Object w = val(v, skip);
                if (w != null) j.put(f.getName(), w);
            }
        }
        return j;
    }

    static Object val(Object v, Set<String> skip) throws Exception {
        if (v == null) return null;
        if (v instanceof Number || v instanceof Boolean || v instanceof String) {
            if (v instanceof Float && (((Float) v).isNaN() || ((Float) v).isInfinite())) return null;
            if (v instanceof Double && (((Double) v).isNaN() || ((Double) v).isInfinite())) return null;
            return v;
        }
        if (v instanceof Uri) return "uri:" + v.toString();
        Class<?> c = v.getClass();
        if (c.isArray()) {
            JSONArray a = new JSONArray();
            int n = Array.getLength(v);
            for (int i = 0; i < n; i++) { Object x = val(Array.get(v, i), skip); a.put(x == null ? JSONObject.NULL : x); }
            return a;
        }
        if (v instanceof List) {
            JSONArray a = new JSONArray();
            for (Object x : (List<?>) v) { Object y = val(x, skip); if (y != null) a.put(y); }
            return a;
        }
        if (c.getName().startsWith("com.novarion.app.nv.")) return to(v, skip);
        return null;   // Bitmap, Canvas, ... not saved
    }

    /** Fills o's fields from j (fields that are missing in j keep their current value). */
    static void from(JSONObject j, Object o, Set<String> skip) throws Exception {
        if (j == null || o == null) return;
        for (Class<?> k = o.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                int m = f.getModifiers();
                if (Modifier.isStatic(m) || Modifier.isTransient(m) || f.isSynthetic() || !j.has(f.getName())) continue;
                if (skip != null && (skip.contains(f.getName()) || skip.contains(k.getSimpleName() + "." + f.getName()))) continue;
                f.setAccessible(true);
                try { set(f, o, j.get(f.getName()), skip); } catch (Throwable ignored) {}
            }
        }
    }

    static void set(Field f, Object o, Object v, Set<String> skip) throws Exception {
        Class<?> t = f.getType();
        boolean fin = Modifier.isFinal(f.getModifiers());
        if (t == int.class) f.setInt(o, ((Number) v).intValue());
        else if (t == long.class) f.setLong(o, ((Number) v).longValue());
        else if (t == float.class) f.setFloat(o, ((Number) v).floatValue());
        else if (t == double.class) f.setDouble(o, ((Number) v).doubleValue());
        else if (t == boolean.class) f.setBoolean(o, (Boolean) v);
        else if (t == String.class) f.set(o, v == JSONObject.NULL ? null : (String) v);
        else if (t == Uri.class) { String s = (String) v; f.set(o, s.startsWith("uri:") ? Uri.parse(s.substring(4)) : null); }
        else if (t.isArray()) {
            JSONArray a = (JSONArray) v;
            Object cur = f.get(o);
            Class<?> ct = t.getComponentType();
            if (cur == null || Array.getLength(cur) != a.length()) {
                if (fin && cur != null) { copyInto(a, cur, ct, skip); return; }
                cur = Array.newInstance(ct, a.length());
                copyInto(a, cur, ct, skip);
                if (!fin) f.set(o, cur);
            } else copyInto(a, cur, ct, skip);
        } else if (List.class.isAssignableFrom(t)) {
            @SuppressWarnings("unchecked") List<Object> l = (List<Object>) f.get(o);
            Class<?> el = elem(f);
            if (l == null || el == null) return;
            l.clear();
            JSONArray a = (JSONArray) v;
            for (int i = 0; i < a.length(); i++) {
                Object x = a.get(i);
                if (el == String.class || el == Integer.class || el == Float.class || el == Long.class || el == Boolean.class) l.add(x);
                else if (x instanceof JSONObject) { Object e = alloc(el); from((JSONObject) x, e, skip); l.add(e); }
            }
        } else if (v instanceof JSONObject && t.getName().startsWith("com.novarion.app.nv.")) {
            Object cur = f.get(o);
            if (cur == null) { cur = alloc(t); if (!fin) f.set(o, cur); }
            from((JSONObject) v, cur, skip);
        }
    }

    static void copyInto(JSONArray a, Object arr, Class<?> ct, Set<String> skip) throws Exception {
        int n = Math.min(a.length(), Array.getLength(arr));
        for (int i = 0; i < n; i++) {
            Object x = a.get(i);
            if (x == JSONObject.NULL) continue;
            if (ct == int.class) Array.setInt(arr, i, ((Number) x).intValue());
            else if (ct == long.class) Array.setLong(arr, i, ((Number) x).longValue());
            else if (ct == float.class) Array.setFloat(arr, i, ((Number) x).floatValue());
            else if (ct == double.class) Array.setDouble(arr, i, ((Number) x).doubleValue());
            else if (ct == boolean.class) Array.setBoolean(arr, i, (Boolean) x);
            else if (ct == String.class) Array.set(arr, i, x);
            else if (ct.isArray() && x instanceof JSONArray) { Object sub = Array.get(arr, i); if (sub != null) copyInto((JSONArray) x, sub, ct.getComponentType(), skip); }
            else if (x instanceof JSONObject) { Object e = Array.get(arr, i); if (e == null) { e = alloc(ct); Array.set(arr, i, e); } from((JSONObject) x, e, skip); }
        }
    }

    static Class<?> elem(Field f) {
        Type g = f.getGenericType();
        if (g instanceof ParameterizedType) {
            Type[] a = ((ParameterizedType) g).getActualTypeArguments();
            if (a.length == 1 && a[0] instanceof Class) return (Class<?>) a[0];
        }
        return null;
    }

    /** No-arg constructor when there is one, else an empty instance (fields default, then filled from JSON). */
    static Object alloc(Class<?> c) throws Exception {
        try { java.lang.reflect.Constructor<?> k = c.getDeclaredConstructor(); k.setAccessible(true); return k.newInstance(); }
        catch (NoSuchMethodException e) {
            Class<?> u = Class.forName("sun.misc.Unsafe");
            Field tf = u.getDeclaredField("theUnsafe"); tf.setAccessible(true);
            Object un = tf.get(null);
            return u.getMethod("allocateInstance", Class.class).invoke(un, c);
        }
    }
}
