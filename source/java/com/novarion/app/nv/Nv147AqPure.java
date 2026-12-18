package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.10 vc47 task 5 (worker aq): pure placement logic of the "Kualitas audio" section inside NvSound's Volume tab
 * (no Android dependencies, tested by qa147/aq).
 *
 * The Volume tab is a ScrollView holding ONE vertical column: knob+meters, EXTRA BOOST, %, "NovarioN volume", slider,
 * Mute..Maximum chips, note. Our section goes right after the note (anchor). Anchor not found -> top of the column anyway
 * (never silently skipped, unlike the vc46 identity match). No column at all -> WRAP (caller wraps the page). Already there -> SKIP.
 */
final class Nv147AqPure {
    private Nv147AqPure() {}

    static final int SKIP = -1, WRAP = -2;
    static final String TAG_SECTION = "nv147aq";

    /**
     * @param hasColumn page is a ScrollView whose first child is a vertical LinearLayout
     * @param labels    one label per column child: TextView text, our section = TAG_SECTION, other views = class name
     * @param anchor    text of the Volume tab note (NvText "snd_note"); may be null/empty
     * @return index to insert at (0..size), SKIP or WRAP
     */
    static int insertIndex(boolean hasColumn, List<String> labels, String anchor) {
        if (!hasColumn || labels == null) return WRAP;
        for (String l : labels) if (TAG_SECTION.equals(l)) return SKIP;   // never twice
        if (anchor != null && anchor.trim().length() > 0) {
            String a = anchor.trim();
            for (int i = labels.size() - 1; i >= 0; i--) {
                String l = labels.get(i);
                if (l != null && a.equals(l.trim())) return i + 1;
            }
        }
        return 0;
    }

    /** Model of the insertion (what Nv147Aq.vol does with real views). */
    static List<String> apply(boolean hasColumn, List<String> labels, String anchor) {
        int at = insertIndex(hasColumn, labels, anchor);
        ArrayList<String> out = new ArrayList<String>();
        if (at == WRAP) {
            out.add(TAG_SECTION);
            out.add("<page>");
            return out;
        }
        if (labels != null) out.addAll(labels);
        if (at >= 0) out.add(at, TAG_SECTION);
        return out;
    }

    /** Where the section ended up, for the log line. */
    static String describe(int at, int size) {
        if (at == SKIP) return "already present";
        if (at == WRAP) return "no column -> wrapped page, section on top";
        if (at == 0) return "anchor missing -> top of Volume tab";
        return "after note (index " + at + "/" + size + ")";
    }
}
