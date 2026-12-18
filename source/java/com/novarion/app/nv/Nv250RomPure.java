package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;

/**
 * 250-F (Nova 14:37, Love Nwantiti North African Remix): per-LINE, per-SEGMENT
 * romanization. The app's own LyricsViewModel.processLyrics only knows
 * Japanese/Korean/Chinese/Hindi/Punjabi + Cyrillic languages, detects the
 * language on the WHOLE song text (unless "Cyrillic by line" is on) and picks
 * the first matching language for every line — so Arabic (Maghrebi/Darija)
 * mixed with French was never romanized at all, and Greek/Hebrew/Thai had no
 * romanizer either. This pure class transliterates every non-Latin segment of
 * a line in place and leaves Latin segments (French, Indonesian, ...) exactly
 * as written. Hanzi is left untouched here (no pinyin table); Nv250Rom adds
 * the Android ICU fallback for leftover segments, and Nv151LyFx prefers the
 * app's own romanized text when it exists (Japanese/Chinese readings).
 * No Android classes; host-tested in qa250/roman.
 */
final class Nv250RomPure {
    private Nv250RomPure() {}

    /** True if the text has a letter outside Latin / Latin Extended. */
    static boolean hasNonLatin(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length();) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            if (isNonLatinLetter(cp)) return true;
        }
        return false;
    }

    static boolean isNonLatinLetter(int cp) {
        if (cp < 0x0250) return false;                       // ASCII + Latin-1 + Latin Extended-A/B
        if (cp >= 0x1E00 && cp <= 0x1EFF) return false;      // Latin Extended Additional (Vietnamese...)
        if (cp >= 0x2C60 && cp <= 0x2C7F) return false;      // Latin Extended-C
        if (cp >= 0xA720 && cp <= 0xA7FF) return false;      // Latin Extended-D
        if (cp >= 0xAB30 && cp <= 0xAB6F) return false;      // Latin Extended-E
        if (cp >= 0xFF21 && cp <= 0xFF5A) return false;      // fullwidth Latin
        return Character.isLetter(cp);
    }

    /** Romanize every non-Latin segment of one line; Latin parts stay verbatim. */
    static String romanize(String s) {
        if (s == null || s.isEmpty() || !hasNonLatin(s)) return s;
        StringBuilder out = new StringBuilder(s.length() + 16);
        int i = 0, n = s.length();
        while (i < n) {
            int cp = s.codePointAt(i);
            int w = Character.charCount(cp);
            if (isArabic(cp)) { i = arabicWord(s, i, out); continue; }
            if (isHebrew(cp)) { i = hebrewWord(s, i, out); continue; }
            if (isGreek(cp)) { i = greekWord(s, i, out); continue; }
            if (isThai(cp)) { i = thaiRun(s, i, out); continue; }
            if (indicBase(cp) >= 0) { i = indicRun(s, i, out); continue; }
            if (isKana(cp)) { i = kanaRun(s, i, out); continue; }
            if (cp == 0x0578 && i + 1 < n && s.charAt(i + 1) == 0x0582) { out.append('u'); i += 2; continue; }
            if (cp == 0x0565 && i + 1 < n && s.charAt(i + 1) == 0x0582) { out.append("ev"); i += 2; continue; }
            String one = single(cp);
            if (one != null) { out.append(one); i += w; continue; }
            out.appendCodePoint(cp);                          // Hanzi etc: Nv250Rom ICU fallback
            i += w;
        }
        return out.toString();
    }

    // ------------------------------------------------------------------ ranges
    static boolean isArabic(int cp) {
        return (cp >= 0x0600 && cp <= 0x06FF) || (cp >= 0x0750 && cp <= 0x077F)
                || (cp >= 0x08A0 && cp <= 0x08FF) || (cp >= 0xFB50 && cp <= 0xFDFF)
                || (cp >= 0xFE70 && cp <= 0xFEFF);
    }
    static boolean isHebrew(int cp) { return cp >= 0x0590 && cp <= 0x05FF; }
    static boolean isGreek(int cp) {
        return (cp >= 0x0370 && cp <= 0x03FF) || (cp >= 0x1F00 && cp <= 0x1FFF);
    }
    static boolean isThai(int cp) { return cp >= 0x0E00 && cp <= 0x0E7F; }
    static boolean isKana(int cp) {
        return (cp >= 0x3040 && cp <= 0x30FF) || (cp >= 0x31F0 && cp <= 0x31FF)
                || (cp >= 0xFF66 && cp <= 0xFF9D);
    }
    /** Devanagari-parallel Indic blocks: returns the block base, or -1. Tamil handled inside. */
    static int indicBase(int cp) {
        if (cp >= 0x0900 && cp <= 0x097F) return 0x0900;      // Devanagari
        if (cp >= 0x0980 && cp <= 0x09FF) return 0x0980;      // Bengali
        if (cp >= 0x0A00 && cp <= 0x0A7F) return 0x0A00;      // Gurmukhi (Punjabi)
        if (cp >= 0x0A80 && cp <= 0x0AFF) return 0x0A80;      // Gujarati
        if (cp >= 0x0B00 && cp <= 0x0B7F) return 0x0B00;      // Oriya
        if (cp >= 0x0B80 && cp <= 0x0BFF) return 0x0B80;      // Tamil (own table)
        if (cp >= 0x0C00 && cp <= 0x0C7F) return 0x0C00;      // Telugu
        if (cp >= 0x0C80 && cp <= 0x0CFF) return 0x0C80;      // Kannada
        if (cp >= 0x0D00 && cp <= 0x0D7F) return 0x0D00;      // Malayalam
        return -1;
    }

    // ------------------------------------------------------------------ Arabic (incl. Maghrebi/Darija letters)
    static String arabicLetter(int cp) {
        switch (cp) {
            case 0x0621: return "'";
            case 0x0622: case 0x0627: case 0x0629: case 0x0649: case 0x0671:
            case 0x06C3: case 0x06C0: case 0x06C2: case 0x06D5: return "a";
            case 0x0623: return "a";
            case 0x0625: case 0x0626: case 0x06CD: case 0x06CE: case 0x06D1: return "i";
            case 0x0624: case 0x06C4: case 0x06C5: case 0x06C7: case 0x06C8:
            case 0x06C9: case 0x06CA: return "u";
            case 0x06C6: return "o";
            case 0x0628: return "b";
            case 0x062A: case 0x0679: return "t";
            case 0x062B: return "th";
            case 0x062C: return "j";
            case 0x062D: case 0x0647: case 0x06C1: case 0x06BE: return "h";
            case 0x062E: return "kh";
            case 0x062F: case 0x0688: case 0x068A: case 0x068F: return "d";
            case 0x0630: case 0x068C: return "dh";
            case 0x0631: case 0x0691: case 0x0699: return "r";
            case 0x0632: return "z";
            case 0x0633: case 0x0635: return "s";
            case 0x0634: return "sh";
            case 0x0636: return "d";
            case 0x0637: return "t";
            case 0x0638: return "z";
            case 0x0639: return "'";
            case 0x063A: return "gh";
            case 0x0641: case 0x06A6: return "f";
            case 0x0642: return "q";
            case 0x0643: case 0x06A9: return "k";
            case 0x0644: case 0x06B5: case 0x06B7: case 0x06B8: return "l";
            case 0x0645: return "m";
            case 0x0646: case 0x06BA: case 0x06B9: case 0x06BB: case 0x06BC: case 0x06BD: return "n";
            case 0x067E: return "p";
            case 0x0686: return "ch";
            case 0x0698: case 0x06B6: return "zh";
            case 0x06A0: case 0x06AD: case 0x06B1: return "ng";
            case 0x06A4: return "v";
            case 0x06AB: case 0x06AF: case 0x06B3: return "g";
            case 0x06CB: case 0x06CF: return "w";
            case 0x06D0: case 0x06D2: case 0x06D3: return "e";
            case 0xFEFB: case 0xFEF7: case 0xFEF9: case 0xFEF5: return "la";   // lam-alef ligatures
            default: return null;
        }
    }

    static boolean arabicMark(int cp) {
        return (cp >= 0x064B && cp <= 0x065F) || cp == 0x0670 || cp == 0x0640
                || (cp >= 0x06D6 && cp <= 0x06ED) || (cp >= 0x08E3 && cp <= 0x08FF);
    }

    /** A few whole words whose unvocalized skeleton reads badly. */
    static String arabicWordDict(String w) {
        if (w.equals("الله")) return "allah";
        if (w.equals("لله")) return "lillah";
        if (w.equals("حبيبي")) return "habibi";
        if (w.equals("حبيبتي")) return "habibti";
        if (w.equals("حبيب")) return "habib";
        if (w.equals("قلبي")) return "qalbi";
        if (w.equals("عمري")) return "omri";
        if (w.equals("من")) return "min";
        if (w.equals("على")) return "ala";
        if (w.equals("إلى")) return "ila";
        if (w.equals("أنا")) return "ana";
        if (w.equals("هو")) return "huwa";
        if (w.equals("هي")) return "hiya";
        if (w.equals("المغرب")) return "al-maghrib";
        if (w.equals("أكبر")) return "akbar";
        return null;
    }

    static boolean sunLetter(int cp) {
        switch (cp) {
            case 0x062A: case 0x062B: case 0x062F: case 0x0630: case 0x0631: case 0x0632:
            case 0x0633: case 0x0634: case 0x0635: case 0x0636: case 0x0637: case 0x0638:
            case 0x0644: case 0x0646: return true;
            default: return false;
        }
    }

    /** One Arabic word (letters + vowel marks) starting at i; returns the next index. */
    static int arabicWord(String s, int i, StringBuilder out) {
        int n = s.length(), j = i;
        while (j < n) {
            int cp = s.codePointAt(j);
            if (cp >= 0x0660 && cp <= 0x0669) { out.append((char) ('0' + cp - 0x0660)); j++; continue; }
            if (cp >= 0x06F0 && cp <= 0x06F9) { out.append((char) ('0' + cp - 0x06F0)); j++; continue; }
            if (cp == 0x060C) { out.append(','); j++; continue; }
            if (cp == 0x061F) { out.append('?'); j++; continue; }
            if (cp == 0x061B) { out.append(';'); j++; continue; }
            break;
        }
        if (j > i) return j;
        j = i;
        while (j < n) {
            int cp = s.codePointAt(j);
            if (arabicLetter(cp) != null || cp == 0x0648 || cp == 0x064A || cp == 0x06CC || arabicMark(cp)) j++;
            else break;
        }
        if (j == i) { out.appendCodePoint(s.codePointAt(i)); return i + 1; }   // unknown Arabic-block char
        String word = s.substring(i, j);
        String dict = arabicWordDict(word.replaceAll("[\\u064B-\\u0652\\u0670\\u0640]", ""));
        if (dict != null) { out.append(dict); return j; }
        List<String> units = new ArrayList<String>();
        List<Boolean> vowel = new ArrayList<Boolean>();
        String prefix = "";
        int k = i;
        // و + article: والقمر -> wal-qamr, والشمس -> wash-shams
        if (j - i > 3 && s.charAt(i) == 'و' && (s.charAt(i + 1) == 'ا' || s.charAt(i + 1) == 'ٱ')
                && s.charAt(i + 2) == 'ل' && arabicLetter(s.codePointAt(i + 3)) != null) {
            int third = s.codePointAt(i + 3);
            prefix = sunLetter(third) ? "wa" + arabicLetter(third) + "-" : "wal-";
            k = i + 3;
        }
        // article ال at word start: al- / assimilated aC- before sun letters
        else if (j - i > 2 && (s.charAt(i) == 'ا' || s.charAt(i) == 'ٱ') && s.charAt(i + 1) == 'ل') {
            int third = s.codePointAt(i + 2);
            String t = arabicLetter(third);
            if (t != null && third != 0x0648 && third != 0x064A) {
                prefix = sunLetter(third) ? "a" + t + "-" : "al-";
                k = i + 2;
            }
        }
        boolean prevVowel = prefix.length() > 0;
        while (k < j) {
            int cp = s.codePointAt(k);
            if (cp == 0x0648 || cp == 0x064A || cp == 0x06CC) {          // و ي ی : vowel or consonant
                boolean asVowel = !units.isEmpty() && !prevVowel
                        && (k + 1 >= j || arabicLetter(s.codePointAt(k + 1)) != null
                            || s.codePointAt(k + 1) == 0x0648 || s.codePointAt(k + 1) == 0x064A);
                String u = cp == 0x0648 ? (asVowel ? "u" : "w") : (asVowel ? "i" : "y");
                units.add(u); vowel.add(asVowel); prevVowel = asVowel; k++; continue;
            }
            if (arabicMark(cp)) {
                String v = null;
                if (cp == 0x064B) v = "an"; else if (cp == 0x064C) v = "un";
                else if (cp == 0x064D) v = "in"; else if (cp == 0x064E || cp == 0x0670) v = "a";
                else if (cp == 0x064F) v = "u"; else if (cp == 0x0650) v = "i";
                else if (cp == 0x0651 && !units.isEmpty() && !vowel.get(vowel.size() - 1)) {
                    // shadda doubles the consonant (not right after the assimilated article)
                    if (!(units.size() == 1 && prefix.endsWith("-")
                            && prefix.length() > 3)) {
                        units.add(units.get(units.size() - 1)); vowel.add(false);
                    }
                }
                if (v != null) { units.add(v); vowel.add(true); prevVowel = true; }
                k++; continue;
            }
            String u = arabicLetter(cp);
            if (u == null) { k++; continue; }
            boolean isV = u.equals("a") || u.equals("i") || u.equals("u") || u.equals("o") || u.equals("e");
            units.add(u); vowel.add(isV); prevVowel = isV; k++;
        }
        // unvocalized opening cluster: حبيبي -> habibi, قلب -> qalb, الحب -> al-hab,
        // أكبر -> akbar (leading hamza/ayin mark dropped, first cluster only)
        int ins = units.size() > 0 && units.get(0).equals("'") ? 1 : 0;
        if (units.size() - ins >= 2 && !vowel.get(ins) && !vowel.get(ins + 1)
                && (units.size() - ins >= 3 || prefix.length() > 0)) {
            if (ins == 1) { units.remove(0); vowel.remove(0); ins = 0; }
            units.add(ins + 1, "a"); vowel.add(ins + 1, true);
        }
        out.append(prefix);
        for (String u : units) out.append(u);
        return j;
    }

    // ------------------------------------------------------------------ Hebrew
    static String hebrewLetter(int cp) {
        switch (cp) {
            case 0x05D0: case 0x05E2: return "'";
            case 0x05D1: return "b"; case 0x05D2: return "g"; case 0x05D3: return "d";
            case 0x05D4: return "h"; case 0x05D5: return "v"; case 0x05D6: return "z";
            case 0x05D7: case 0x05DA: return "kh"; case 0x05D8: return "t";
            case 0x05DB: return "k"; case 0x05DC: return "l";
            case 0x05DE: case 0x05DD: return "m"; case 0x05E0: case 0x05DF: return "n";
            case 0x05E1: return "s"; case 0x05E4: return "p"; case 0x05E3: return "f";
            case 0x05E6: case 0x05E5: return "ts"; case 0x05E7: return "q";
            case 0x05E8: return "r"; case 0x05E9: return "sh"; case 0x05EA: return "t";
            default: return null;
        }
    }

    static int hebrewWord(String s, int i, StringBuilder out) {
        int n = s.length(), j = i;
        while (j < n) {
            int cp = s.codePointAt(j);
            if (hebrewLetter(cp) != null || cp == 0x05D9 || (cp >= 0x05B0 && cp <= 0x05C7)) j++;
            else break;
        }
        if (j == i) { out.appendCodePoint(s.codePointAt(i)); return i + 1; }
        boolean prevVowel = false, any = false;
        for (int k = i; k < j; k++) {
            if (k == i && (s.charAt(k) == 0x05D0 || s.charAt(k) == 0x05E2) && k + 1 < j) {
                if (s.charAt(k + 1) == 0x05D5) {
                    out.append('o'); k++;
                    while (k + 1 < j && s.charAt(k + 1) >= 0x05B0 && s.charAt(k + 1) <= 0x05C7) k++;
                    prevVowel = true; any = true; continue;
                }
                if (hebrewLetter(s.codePointAt(k + 1)) != null || s.charAt(k + 1) == 0x05D9) {
                    out.append('a'); prevVowel = true; any = true; continue;
                }
            }
            int cp = s.charAt(k);
            if (cp == 0x05D5 && k + 1 < j && (s.charAt(k + 1) == 0x05B9 || s.charAt(k + 1) == 0x05BA)) {
                out.append('o'); k++; prevVowel = true; any = true; continue;
            }
            if (cp == 0x05D5 && k + 1 < j && s.charAt(k + 1) == 0x05BC) {
                out.append('u'); k++; prevVowel = true; any = true; continue;
            }
            if (cp == 0x05D9) {                                            // י : i or y
                boolean asVowel = any && !prevVowel
                        && (k + 1 >= j || hebrewLetter(s.codePointAt(k + 1)) != null);
                out.append(asVowel ? 'i' : 'y'); prevVowel = asVowel; any = true; continue;
            }
            if (cp >= 0x05B0 && cp <= 0x05C7) {                            // niqqud
                String v = null;
                if (cp == 0x05B0) v = k + 1 < j ? "e" : null;
                else if (cp == 0x05B1 || cp == 0x05B5 || cp == 0x05B6) v = "e";
                else if (cp == 0x05B2 || cp == 0x05B7 || cp == 0x05B8) v = "a";
                else if (cp == 0x05B3 || cp == 0x05B9 || cp == 0x05BA) v = "o";
                else if (cp == 0x05B4) v = "i";
                else if (cp == 0x05BB) v = "u";
                if (v != null) { out.append(v); prevVowel = true; }
                continue;
            }
            String u = hebrewLetter(cp);
            if (u != null) {
                if (!(u.equals("'") && !any)) out.append(u);               // drop leading alef/ayin mark
                prevVowel = false; any = true;
            }
        }
        return j;
    }

    // ------------------------------------------------------------------ Greek
    static int greekBase(int cp) {                                          // strip tonos/dialytika, keep case
        if (cp >= 0x1F00 && cp <= 0x1F0F) return cp % 2 == 0 ? 0x03B1 : 0x0391;
        if (cp >= 0x1F10 && cp <= 0x1F1F) return cp % 2 == 0 ? 0x03B5 : 0x0395;
        if (cp >= 0x1F20 && cp <= 0x1F2F) return cp % 2 == 0 ? 0x03B7 : 0x0397;
        if (cp >= 0x1F30 && cp <= 0x1F3F) return cp % 2 == 0 ? 0x03B9 : 0x0399;
        if (cp >= 0x1F40 && cp <= 0x1F4F) return cp % 2 == 0 ? 0x03BF : 0x039F;
        if (cp >= 0x1F50 && cp <= 0x1F5F) return cp % 2 == 0 ? 0x03C5 : 0x03A5;
        if (cp >= 0x1F60 && cp <= 0x1F6F) return cp % 2 == 0 ? 0x03C9 : 0x03A9;
        if (cp >= 0x1F80 && cp <= 0x1F8F) return 0x03B1;
        if (cp >= 0x1F90 && cp <= 0x1F9F) return 0x03B7;
        if (cp >= 0x1FA0 && cp <= 0x1FAF) return 0x03C9;
        switch (cp) {
            case 0x0386: return 0x0391; case 0x0388: return 0x0395; case 0x0389: return 0x0397;
            case 0x038A: case 0x03AA: return 0x0399; case 0x038C: return 0x039F;
            case 0x038E: case 0x03AB: return 0x03A5; case 0x038F: return 0x03A9;
            case 0x03AC: return 0x03B1; case 0x03AD: return 0x03B5; case 0x03AE: return 0x03B7;
            case 0x03AF: case 0x03CA: case 0x0390: return 0x03B9; case 0x03CC: return 0x03BF;
            case 0x03CD: case 0x03CB: case 0x03B0: return 0x03C5; case 0x03CE: return 0x03C9;
            default: return cp;
        }
    }

    static String greekLetter(int lower) {
        switch (lower) {
            case 0x03B1: return "a"; case 0x03B2: return "v"; case 0x03B3: return "g";
            case 0x03B4: return "d"; case 0x03B5: return "e"; case 0x03B6: return "z";
            case 0x03B7: return "i"; case 0x03B8: return "th"; case 0x03B9: return "i";
            case 0x03BA: return "k"; case 0x03BB: return "l"; case 0x03BC: return "m";
            case 0x03BD: return "n"; case 0x03BE: return "x"; case 0x03BF: return "o";
            case 0x03C0: return "p"; case 0x03C1: return "r";
            case 0x03C3: case 0x03C2: return "s"; case 0x03C4: return "t";
            case 0x03C5: return "y"; case 0x03C6: return "f"; case 0x03C7: return "kh";
            case 0x03C8: return "ps"; case 0x03C9: return "o";
            default: return null;
        }
    }

    static int greekWord(String s, int i, StringBuilder out) {
        int n = s.length(), j = i;
        while (j < n && isGreek(s.codePointAt(j)) && greekLetter(Character.toLowerCase(greekBase(s.codePointAt(j)))) != null) j++;
        if (j == i) { out.appendCodePoint(s.codePointAt(i)); return i + 1; }
        int k = i;
        while (k < j) {
            int a = Character.toLowerCase(greekBase(s.charAt(k)));
            boolean upper = Character.isUpperCase(s.charAt(k));
            String u = null; int adv = 1;
            if (k + 1 < j) {
                int b = Character.toLowerCase(greekBase(s.charAt(k + 1)));
                boolean dia = s.charAt(k + 1) == 0x03CA || s.charAt(k + 1) == 0x03CB
                        || s.charAt(k + 1) == 0x0390 || s.charAt(k + 1) == 0x03B0;
                if (!dia) {
                    if (a == 0x03BF && b == 0x03C5) u = "ou";
                    else if (a == 0x03B5 && b == 0x03B9) u = "i";
                    else if (a == 0x03BF && b == 0x03B9) u = "i";
                    else if (a == 0x03B1 && b == 0x03B9) u = "e";
                    else if (a == 0x03C5 && b == 0x03B9) u = "i";
                    else if (a == 0x03B1 && b == 0x03C5) u = voicedNext(s, k + 2, j) ? "av" : "af";
                    else if (a == 0x03B5 && b == 0x03C5) u = voicedNext(s, k + 2, j) ? "ev" : "ef";
                    else if (a == 0x03B7 && b == 0x03C5) u = voicedNext(s, k + 2, j) ? "iv" : "if";
                    else if (a == 0x03BC && b == 0x03C0) u = k == i ? "b" : "mp";
                    else if (a == 0x03BD && b == 0x03C4) u = k == i ? "d" : "nt";
                    else if (a == 0x03B3 && b == 0x03BA) u = k == i ? "g" : "ngk";
                    else if (a == 0x03C4 && b == 0x03C3) u = "ts";
                    else if (a == 0x03C4 && b == 0x03B6) u = "tz";
                    else if (a == 0x03B3 && b == 0x03B3) u = "ng";
                    else if (a == 0x03B3 && b == 0x03BE) u = "nx";
                    else if (a == 0x03B3 && b == 0x03C7) u = "nkh";
                    if (u != null) adv = 2;
                }
            }
            if (u == null) u = greekLetter(a);
            if (u != null) out.append(upper ? cap(u) : u);
            k += adv;
        }
        return j;
    }

    static boolean voicedNext(String s, int k, int j) {
        if (k >= j) return false;
        int b = Character.toLowerCase(greekBase(s.charAt(k)));
        return "αεηιουωβγδζλμνρ".indexOf(b) >= 0;
    }

    static String cap(String u) {
        return u.isEmpty() ? u : Character.toUpperCase(u.charAt(0)) + u.substring(1);
    }

    // ------------------------------------------------------------------ Cyrillic / Armenian / Georgian / Hangul (single char)
    static String single(int cp) {
        if (cp >= 0x0400 && cp <= 0x04FF) {
            String u = cyrillic(Character.toLowerCase(cp));
            return u == null ? null : (Character.isUpperCase(cp) ? cap(u) : u);
        }
        if (cp >= 0x0530 && cp <= 0x058F) {
            if (cp == 0x0587) return "ev";                                  // և
            String u = armenian(Character.toLowerCase(cp));
            return u == null ? null : (Character.isUpperCase(cp) ? cap(u) : u);
        }
        if (cp >= 0x10A0 && cp <= 0x10FF) return georgian(cp);
        if (cp >= 0xAC00 && cp <= 0xD7A3) return hangul(cp);
        if (cp >= 0x3131 && cp <= 0x318E) return jamo(cp);
        if (cp >= 0xFF10 && cp <= 0xFF19) return String.valueOf((char) ('0' + cp - 0xFF10));
        return null;
    }

    static String cyrillic(int lower) {
        switch (lower) {
            case 0x0430: return "a"; case 0x0431: return "b"; case 0x0432: return "v";
            case 0x0433: case 0x0491: return "g"; case 0x0434: return "d";
            case 0x0435: case 0x044D: return "e"; case 0x0451: return "yo";
            case 0x0436: return "zh"; case 0x0437: return "z";
            case 0x0438: case 0x0456: case 0x0457: return lower == 0x0457 ? "yi" : "i";
            case 0x0439: return "y"; case 0x043A: return "k"; case 0x043B: return "l";
            case 0x043C: return "m"; case 0x043D: return "n"; case 0x043E: return "o";
            case 0x043F: return "p"; case 0x0440: return "r"; case 0x0441: return "s";
            case 0x0442: return "t"; case 0x0443: return "u"; case 0x0444: return "f";
            case 0x0445: case 0x04BB: return "kh"; case 0x0446: return "ts";
            case 0x0447: return "ch"; case 0x0448: return "sh"; case 0x0449: return "shch";
            case 0x044A: case 0x044C: return "";
            case 0x044B: return "y"; case 0x044E: return "yu"; case 0x044F: return "ya";
            case 0x0454: return "ye"; case 0x0452: return "dj"; case 0x045B: return "c";
            case 0x045F: return "dzh"; case 0x0455: return "dz"; case 0x0453: return "gj";
            case 0x045C: return "kj"; case 0x045E: return "w";
            case 0x04A3: return "ng"; case 0x04E9: case 0x04E8: return "o";
            case 0x04AF: case 0x04B1: return "u"; case 0x04D9: return "a";
            case 0x0493: return "gh"; case 0x049B: return "q"; case 0x04B3: return "h";
            case 0x045D: return "i"; case 0x04EF: return "u"; case 0x04B7: return "ch";
            case 0x0458: return "j"; case 0x04B9: return "h"; case 0x04A5: return "ng";
            case 0x04BD: return "ts"; case 0x04C8: return "j"; case 0x04E3: return "i";
            case 0x04D5: return "ae"; case 0x04D7: return "e"; case 0x04F3: return "u";
            default: return null;
        }
    }

    static String armenian(int lower) {
        switch (lower) {
            case 0x0561: return "a"; case 0x0562: return "b"; case 0x0563: return "g";
            case 0x0564: return "d"; case 0x0565: case 0x0567: return "e";
            case 0x0566: return "z"; case 0x0568: return "y"; case 0x0569: return "t";
            case 0x056A: return "zh"; case 0x056B: return "i"; case 0x056C: return "l";
            case 0x056D: return "kh"; case 0x056E: return "ts"; case 0x056F: return "k";
            case 0x0570: return "h"; case 0x0571: return "dz"; case 0x0572: return "gh";
            case 0x0573: return "tch"; case 0x0574: return "m"; case 0x0575: return "y";
            case 0x0576: return "n"; case 0x0577: return "sh"; case 0x0578: return "o";
            case 0x0579: return "ch"; case 0x057A: return "p"; case 0x057B: return "j";
            case 0x057C: case 0x0580: return "r"; case 0x057D: return "s";
            case 0x057E: return "v"; case 0x057F: return "t"; case 0x0581: return "ts";
            case 0x0582: return "w"; case 0x0583: return "p"; case 0x0584: return "q";
            case 0x0585: return "o"; case 0x0586: return "f";
            default: return null;
        }
    }

    static String georgian(int cp) {
        switch (cp) {
            case 0x10D0: return "a"; case 0x10D1: return "b"; case 0x10D2: return "g";
            case 0x10D3: return "d"; case 0x10D4: return "e"; case 0x10D5: return "v";
            case 0x10D6: return "z"; case 0x10D7: return "t"; case 0x10D8: return "i";
            case 0x10D9: return "k"; case 0x10DA: return "l"; case 0x10DB: return "m";
            case 0x10DC: return "n"; case 0x10DD: return "o"; case 0x10DE: return "p";
            case 0x10DF: return "zh"; case 0x10E0: return "r"; case 0x10E1: return "s";
            case 0x10E2: return "t"; case 0x10E3: return "u"; case 0x10E4: return "p";
            case 0x10E5: return "q"; case 0x10E6: return "gh"; case 0x10E7: return "q";
            case 0x10E8: return "sh"; case 0x10E9: return "ch"; case 0x10EA: return "ts";
            case 0x10EB: return "dz"; case 0x10EC: return "ts"; case 0x10ED: return "ch";
            case 0x10EE: return "kh"; case 0x10EF: return "j"; case 0x10F0: return "h";
            default: return null;
        }
    }

    static final String[] H_INIT = {"g","kk","n","d","tt","r","m","b","pp","s","ss","","j","jj","ch","k","t","p","h"};
    static final String[] H_MED = {"a","ae","ya","yae","eo","e","yeo","ye","o","wa","wae","oe","yo","u","wo","we","wi","yu","eu","ui","i"};
    static final String[] H_FIN = {"","k","k","k","n","n","n","t","l","k","m","l","l","l","p","l","m","p","p","t","t","ng","t","t","k","t","p","t"};

    static String hangul(int cp) {
        int v = cp - 0xAC00;
        return H_INIT[v / 588] + H_MED[(v % 588) / 28] + H_FIN[v % 28];
    }

    static String jamo(int cp) {
        String j = "g kk n d tt r m b pp s ss j jj ch k t p h a ae ya yae eo e yeo ye o wa wae oe yo u wo we wi yu eu ui i";
        String[] parts = j.split(" ");
        int idx = cp - 0x3131;
        // compatibility jamo order differs; only the common letters are mapped exactly below
        switch (cp) {
            case 0x3131: return "g"; case 0x3132: return "kk"; case 0x3134: return "n";
            case 0x3137: return "d"; case 0x3139: return "r"; case 0x3141: return "m";
            case 0x3142: return "b"; case 0x3145: return "s"; case 0x3147: return "ng";
            case 0x3148: return "j"; case 0x314A: return "ch"; case 0x314B: return "k";
            case 0x314C: return "t"; case 0x314D: return "p"; case 0x314E: return "h";
            case 0x314F: return "a"; case 0x3150: return "ae"; case 0x3151: return "ya";
            case 0x3153: return "eo"; case 0x3154: return "e"; case 0x3155: return "yeo";
            case 0x3157: return "o"; case 0x315B: return "yo"; case 0x315C: return "u";
            case 0x3160: return "yu"; case 0x3161: return "eu"; case 0x3163: return "i";
            default: return idx >= 0 && idx < parts.length ? parts[idx] : null;
        }
    }

    // ------------------------------------------------------------------ Indic (Devanagari-parallel + Tamil)
    static String indicVowel(int off) {                                     // independent vowel, offset in block
        switch (off) {
            case 0x05: return "a"; case 0x06: return "aa"; case 0x07: return "i";
            case 0x08: return "ee"; case 0x09: return "u"; case 0x0A: return "oo";
            case 0x0B: return "ri"; case 0x0C: return "li"; case 0x0E: return "e";
            case 0x0F: return "e"; case 0x10: return "ai"; case 0x12: return "o";
            case 0x13: return "o"; case 0x14: return "au"; case 0x60: return "ri";
            case 0x61: return "li"; default: return null;
        }
    }

    static String indicCons(int off) {
        switch (off) {
            case 0x15: return "k"; case 0x16: return "kh"; case 0x17: return "g";
            case 0x18: return "gh"; case 0x19: return "ng"; case 0x1A: return "ch";
            case 0x1B: return "chh"; case 0x1C: return "j"; case 0x1D: return "jh";
            case 0x1E: return "ny"; case 0x1F: return "t"; case 0x20: return "th";
            case 0x21: return "d"; case 0x22: return "dh"; case 0x23: return "n";
            case 0x24: return "t"; case 0x25: return "th"; case 0x26: return "d";
            case 0x27: return "dh"; case 0x28: return "n"; case 0x2A: return "p";
            case 0x2B: return "ph"; case 0x2C: return "b"; case 0x2D: return "bh";
            case 0x2E: return "m"; case 0x2F: return "y"; case 0x30: return "r";
            case 0x31: return "r"; case 0x32: return "l"; case 0x33: return "l";
            case 0x35: return "v"; case 0x36: return "sh"; case 0x37: return "sh";
            case 0x38: return "s"; case 0x39: return "h";
            case 0x58: return "q"; case 0x59: return "kh"; case 0x5A: return "gh";
            case 0x5B: return "z"; case 0x5C: return "r"; case 0x5D: return "rh";
            case 0x5E: return "f"; case 0x5F: return "y";
            default: return null;
        }
    }

    static String indicMatra(int off) {
        switch (off) {
            case 0x3E: return "aa"; case 0x3F: return "i"; case 0x40: return "ee";
            case 0x41: return "u"; case 0x42: return "oo"; case 0x43: return "ri";
            case 0x44: return "li"; case 0x46: return "e"; case 0x47: return "e";
            case 0x48: return "ai"; case 0x4A: return "o"; case 0x4B: return "o";
            case 0x4C: return "au"; case 0x62: return "li"; case 0x63: return "li";
            default: return null;
        }
    }

    static String tamilCons(int off) {
        switch (off) {
            case 0x15: return "k"; case 0x19: return "ng"; case 0x1A: return "ch";
            case 0x1E: return "ny"; case 0x1F: return "t"; case 0x23: return "n";
            case 0x24: return "th"; case 0x28: return "n"; case 0x2A: return "p";
            case 0x2E: return "m"; case 0x2F: return "y"; case 0x30: return "r";
            case 0x32: return "l"; case 0x35: return "v"; case 0x34: return "zh";
            case 0x33: return "l"; case 0x31: return "r"; case 0x29: return "n";
            case 0x1C: return "j"; case 0x37: return "sh"; case 0x38: return "s";
            case 0x39: return "h"; case 0x15 + 0x100: return "k";
            default: return null;
        }
    }

    /** One Indic run (word): consonant + inherent a, matra replaces it, virama kills it,
     *  word-final inherent a dropped (Hindi/Punjabi style: राम -> ram). */
    static int indicRun(String s, int i, StringBuilder out) {
        int base = indicBase(s.codePointAt(i));
        boolean tamil = base == 0x0B80;
        int n = s.length(), j = i;
        List<String> syl = new ArrayList<String>();                          // finished syllables
        String pending = null;                                               // consonant awaiting its vowel
        while (j < n) {
            int cp = s.codePointAt(j);
            if (indicBase(cp) != base) break;
            int off = cp - base;
            if (off >= 0x66 && off <= 0x6F) {                                // digits
                if (pending != null) { syl.add(pending + "a"); pending = null; }
                syl.add(String.valueOf((char) ('0' + off - 0x66))); j++; continue;
            }
            String cons = tamil ? tamilCons(off) : indicCons(off);
            if (cons != null) {
                if (pending != null) syl.add(pending + "a");
                pending = cons; j++; continue;
            }
            String vow = indicVowel(off);
            if (vow != null) {
                if (pending != null) { syl.add(pending + "a"); pending = null; }
                syl.add(vow); j++; continue;
            }
            String matra = indicMatra(off);
            if (tamil && off == 0x47) matra = "ee";
            if (tamil && off == 0x4B) matra = "oo";
            if (matra != null) {
                if (pending != null) { syl.add(pending + matra); pending = null; }
                else syl.add(matra);
                j++; continue;
            }
            if (off == 0x4D) {                                              // virama / pulli
                if (pending != null) { syl.add(pending); pending = null; }
                j++; continue;
            }
            if (off == 0x3C) {                                              // nukta: क़ q, ज़ z, फ़ f...
                if (pending != null) {
                    if (pending.equals("k")) pending = "q";
                    else if (pending.equals("kh")) pending = "kh";
                    else if (pending.equals("g")) pending = "gh";
                    else if (pending.equals("j")) pending = "z";
                    else if (pending.equals("ph")) pending = "f";
                    else if (pending.equals("d")) pending = "r";
                    else if (pending.equals("dh")) pending = "rh";
                }
                j++; continue;
            }
            if (off == 0x70) {                                              // Gurmukhi tippi
                if (pending != null) { syl.add(pending + "a"); pending = null; }
                syl.add("n"); j++; continue;
            }
            if (off == 0x71) { j++; continue; }                             // Gurmukhi addak (gemination)
            if (off == 0x02 || off == 0x01) {                               // anusvara / chandrabindu
                if (pending != null) { syl.add(pending + "a"); pending = null; }
                syl.add("n"); j++; continue;
            }
            if (off == 0x03) {                                              // visarga
                if (pending != null) { syl.add(pending + "a"); pending = null; }
                syl.add("h"); j++; continue;
            }
            if (off == 0x3D) { j++; continue; }                             // avagraha
            break;
        }
        if (j == i) { out.appendCodePoint(s.codePointAt(i)); return i + 1; }
        if (pending != null) syl.add(syl.isEmpty() ? pending + "a" : pending);   // final inherent dropped
        // schwa deletion (Hindi/Punjabi/Gujarati only): तुमसे -> tumse,
        // करता -> kartaa (not first syllable, only before an explicit vowel)
        for (int x = 1; (base == 0x0900 || base == 0x0A00 || base == 0x0A80) && x + 1 < syl.size(); x++) {
            String cur = syl.get(x), nxt = syl.get(x + 1);
            if (cur.endsWith("a") && !cur.endsWith("aa") && cur.length() > 1
                    && (nxt.contains("aa") || nxt.contains("ee") || nxt.contains("oo")
                        || nxt.contains("ai") || nxt.contains("au")
                        || nxt.endsWith("e") || nxt.endsWith("o") || nxt.endsWith("i") || nxt.endsWith("u"))) {
                syl.set(x, cur.substring(0, cur.length() - 1));
            }
        }
        for (String x : syl) out.append(x);
        return j;
    }

    // ------------------------------------------------------------------ Thai (simplified)
    static String thaiCons(int cp) {
        switch (cp) {
            case 0x0E01: return "k"; case 0x0E02: case 0x0E03: case 0x0E04: case 0x0E05: return "kh";
            case 0x0E06: return "kh"; case 0x0E07: return "ng";
            case 0x0E08: case 0x0E09: case 0x0E0A: case 0x0E0C: return "ch";
            case 0x0E0B: return "s"; case 0x0E0D: return "y";
            case 0x0E0E: case 0x0E14: return "d"; case 0x0E0F: case 0x0E15: return "t";
            case 0x0E10: case 0x0E11: case 0x0E12: case 0x0E16: case 0x0E17: case 0x0E18: return "th";
            case 0x0E13: case 0x0E19: return "n"; case 0x0E1A: return "b"; case 0x0E1B: return "p";
            case 0x0E1C: case 0x0E1E: case 0x0E20: return "ph"; case 0x0E1D: case 0x0E1F: return "f";
            case 0x0E21: return "m"; case 0x0E22: return "y"; case 0x0E23: return "r";
            case 0x0E24: return "rue"; case 0x0E25: return "l"; case 0x0E26: return "lue";
            case 0x0E27: return "w"; case 0x0E28: case 0x0E29: case 0x0E2A: return "s";
            case 0x0E2B: return "h"; case 0x0E2C: return "l"; case 0x0E2D: return "o";
            case 0x0E2E: return "h"; default: return null;
        }
    }

    static boolean thaiPreVowel(int cp) { return cp >= 0x0E40 && cp <= 0x0E44; }
    static String thaiPre(int cp) {
        switch (cp) {
            case 0x0E40: return "e"; case 0x0E41: return "ae"; case 0x0E42: return "o";
            case 0x0E43: case 0x0E44: return "ai"; default: return "";
        }
    }
    static String thaiMark(int cp) {
        switch (cp) {
            case 0x0E30: case 0x0E31: case 0x0E32: return "a";
            case 0x0E33: return "am";
            case 0x0E34: case 0x0E35: return "i";
            case 0x0E36: case 0x0E37: return "ue";
            case 0x0E38: case 0x0E39: return "u";
            case 0x0E47: return "o";
            default: return null;
        }
    }

    static int thaiRun(String s, int i, StringBuilder out) {
        int n = s.length(), j = i;
        List<String> parts = new ArrayList<String>();
        String pre = null;                                                   // preposed vowel awaiting consonant
        boolean lastWasCons = false;
        int prevCons = 0;
        while (j < n) {
            int cp = s.codePointAt(j);
            if (!isThai(cp)) break;
            if (cp >= 0x0E50 && cp <= 0x0E59) { parts.add(String.valueOf((char) ('0' + cp - 0x0E50))); j++; lastWasCons = false; continue; }
            if (thaiPreVowel(cp)) { pre = thaiPre(cp); j++; lastWasCons = false; continue; }
            String cons = thaiCons(cp);
            if (cons != null) {
                // inherent a between consonants (not in true clusters กร กล กว ปร พล คว...,
                // and not after a vowel part: โลก -> lok, เสมอ -> semo)
                boolean cluster = (cp == 0x0E23 || cp == 0x0E25 || cp == 0x0E27)
                        && (prevCons == 0x0E01 || prevCons == 0x0E02 || prevCons == 0x0E04
                            || prevCons == 0x0E15 || prevCons == 0x0E1B || prevCons == 0x0E1C
                            || prevCons == 0x0E1E || prevCons == 0x0E1F || prevCons == 0x0E1A
                            || prevCons == 0x0E14 || prevCons == 0x0E17);
                if (lastWasCons && pre == null && parts.size() == 1 && !cluster && cp != 0x0E2D) {
                    parts.add("a");
                }
                prevCons = cp;
                if (cp == 0x0E22 && !parts.isEmpty() && parts.get(parts.size() - 1).equals("ai")
                        && (j + 1 >= n || !isThai(s.codePointAt(j + 1)))) {
                    j++; lastWasCons = false; continue;                       // ไทย -> thai, not thaiy
                }
                parts.add(cons);
                boolean hadPre = pre != null;
                if (hadPre) { parts.add(pre); pre = null; }
                j++; lastWasCons = !hadPre; continue;
            }
            String mark = thaiMark(cp);
            if (mark != null) { parts.add(mark); j++; lastWasCons = false; continue; }
            if (cp == 0x0E4C) {                                             // ์ silencer: drop last consonant
                if (!parts.isEmpty()) parts.remove(parts.size() - 1);
                j++; lastWasCons = false; continue;
            }
            if (cp == 0x0E2F || cp == 0x0E46 || (cp >= 0x0E48 && cp <= 0x0E4B)) { j++; continue; }  // ๆ ฯ tones
            break;
        }
        if (j == i) { out.appendCodePoint(s.codePointAt(i)); return i + 1; }
        if (pre != null) parts.add(pre);
        for (String p : parts) out.append(p);
        return j;
    }

    // ------------------------------------------------------------------ Kana
    static int kanaBase(int cp) {
        if (cp >= 0x30A1 && cp <= 0x30F6) return cp - 0x60;                  // katakana -> hiragana
        if (cp >= 0xFF66 && cp <= 0xFF9D) return cp;                         // halfwidth: left to ICU
        return cp;
    }

    static String kana(int cp) {
        switch (cp) {
            case 0x3042: return "a"; case 0x3044: return "i"; case 0x3046: return "u";
            case 0x3048: return "e"; case 0x304A: return "o";
            case 0x304B: return "ka"; case 0x304D: return "ki"; case 0x304F: return "ku";
            case 0x3051: return "ke"; case 0x3053: return "ko";
            case 0x304C: return "ga"; case 0x304E: return "gi"; case 0x3050: return "gu";
            case 0x3052: return "ge"; case 0x3054: return "go";
            case 0x3055: return "sa"; case 0x3057: return "shi"; case 0x3059: return "su";
            case 0x305B: return "se"; case 0x305D: return "so";
            case 0x3056: return "za"; case 0x3058: return "ji"; case 0x305A: return "zu";
            case 0x305C: return "ze"; case 0x305E: return "zo";
            case 0x305F: return "ta"; case 0x3061: return "chi"; case 0x3064: return "tsu";
            case 0x3066: return "te"; case 0x3068: return "to";
            case 0x3060: return "da"; case 0x3062: return "ji"; case 0x3065: return "zu";
            case 0x3067: return "de"; case 0x3069: return "do";
            case 0x306A: return "na"; case 0x306B: return "ni"; case 0x306C: return "nu";
            case 0x306D: return "ne"; case 0x306E: return "no";
            case 0x306F: return "ha"; case 0x3072: return "hi"; case 0x3075: return "fu";
            case 0x3078: return "he"; case 0x307B: return "ho";
            case 0x3070: return "ba"; case 0x3073: return "bi"; case 0x3076: return "bu";
            case 0x3079: return "be"; case 0x307C: return "bo";
            case 0x3071: return "pa"; case 0x3074: return "pi"; case 0x3077: return "pu";
            case 0x307A: return "pe"; case 0x307D: return "po";
            case 0x307E: return "ma"; case 0x307F: return "mi"; case 0x3080: return "mu";
            case 0x3081: return "me"; case 0x3082: return "mo";
            case 0x3084: return "ya"; case 0x3086: return "yu"; case 0x3088: return "yo";
            case 0x3089: return "ra"; case 0x308A: return "ri"; case 0x308B: return "ru";
            case 0x308C: return "re"; case 0x308D: return "ro";
            case 0x308F: return "wa"; case 0x3090: return "i"; case 0x3091: return "e";
            case 0x3092: return "o"; case 0x3093: return "n";
            case 0x3041: return "a"; case 0x3043: return "i"; case 0x3045: return "u";
            case 0x3047: return "e"; case 0x3049: return "o";
            case 0x3083: return "ya"; case 0x3085: return "yu"; case 0x3087: return "yo";
            case 0x3063: return "";                                          // sokuon, handled by caller
            case 0x3094: return "vu"; case 0x30F5: return "ka"; case 0x30F6: return "ke";
            default: return null;
        }
    }

    static int kanaRun(String s, int i, StringBuilder out) {
        int n = s.length(), j = i;
        StringBuilder buf = new StringBuilder();
        boolean sokuon = false;
        while (j < n) {
            int cp = s.codePointAt(j);
            if (!isKana(cp)) break;
            int base = kanaBase(cp);
            if (base == 0x3063) { sokuon = true; j++; continue; }            // っ
            if (cp == 0x30FC) {                                              // ー long vowel
                if (buf.length() > 0) buf.append(buf.charAt(buf.length() - 1));
                j++; continue;
            }
            String u = kana(base);
            if (u == null) break;
            // small ゃゅょ / ぁぃぅぇぉ combo with the previous syllable
            boolean smallY = base == 0x3083 || base == 0x3085 || base == 0x3087;
            boolean smallV = base >= 0x3041 && base <= 0x3049 && base % 2 == 1;
            if ((smallY || smallV) && buf.length() > 0) {
                int last = buf.length() - 1;
                char lv = buf.charAt(last);
                if ("aiueo".indexOf(lv) >= 0) buf.deleteCharAt(last);
                if (smallY) {
                    // shi/chi/ji + ょ -> sho/cho/jo, but ki/ni/hi... keep the y: kyo, nya
                    String stem = buf.toString();
                    boolean palatal = stem.endsWith("sh") || stem.endsWith("ch") || stem.endsWith("j");
                    buf.append(palatal ? u.substring(1) : u);
                } else buf.append(u);
                j++; continue;
            }
            if (base == 0x3093 && j + 1 < n && isKana(s.codePointAt(j + 1))) {   // ん before b/p/m -> m
                String nx = kana(kanaBase(s.codePointAt(j + 1)));
                if (nx != null && nx.length() > 0 && "bpm".indexOf(nx.charAt(0)) >= 0) u = "m";
            }
            if (sokuon && u.length() > 0) {
                buf.append(u.startsWith("ch") ? 't' : u.charAt(0));
                sokuon = false;
            }
            buf.append(u);
            j++;
        }
        if (j == i) { out.appendCodePoint(s.codePointAt(i)); return i + 1; }
        out.append(buf);
        return j;
    }
}
