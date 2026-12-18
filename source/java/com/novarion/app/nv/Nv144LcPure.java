package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;

/** 1.07 vc44 worker "off": pure helpers of the licence page (VM-tested). */
public final class Nv144LcPure {
    private Nv144LcPure() {}

    /** Splits s into pieces of at most max chars, preferring a line break; never loses or duplicates a character. */
    public static List<String> chunks(String s, int max) {
        List<String> out = new ArrayList<String>();
        if (s == null || s.length() == 0) return out;
        if (max < 1) max = 1;
        int i = 0, n = s.length();
        while (i < n) {
            int end = Math.min(n, i + max);
            if (end < n) {
                int nl = s.lastIndexOf('\n', end - 1);
                if (nl >= i + max / 2) end = nl + 1;
            }
            out.add(s.substring(i, end));
            i = end;
        }
        return out;
    }
}
