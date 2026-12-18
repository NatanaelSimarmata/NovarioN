package com.novarion.app.nv;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;

/**
 * r6-mp: Android Motion Photo (Google "Motion Photo format 1.0", developer.android.com/media/platform/motion-photo-format) writer — pure part
 * (no android.*), unit-tested in qa157/mp/.
 *
 * File layout written:  [JPEG: SOI, APP0/EXIF kept, NEW APP1 XMP, rest of the JPEG up to and incl. EOI] [MP4 bytes, ftyp first] — nothing after.
 * XMP: GCamera:MotionPhoto=1, MotionPhotoVersion=1, MotionPhotoPresentationTimestampUs, legacy MicroVideo* fields (MicroVideoOffset = mp4 length =
 * bytes from the end of the file), Container:Directory [Primary image/jpeg Length 0 Padding 0, MotionPhoto video/mp4 Length = mp4 length].
 * Video start = fileSize - Length = end of the JPEG (EOI) + Padding(0): tightly packed as the spec requires.
 */
public final class Nv157MpPure {
    private Nv157MpPure() {}

    static final Charset UTF8 = Charset.forName("UTF-8");
    public static final String XMP_ID = "http://ns.adobe.com/xap/1.0/";   // APP1 identifier, followed by one 0x00 byte
    public static final String NS_CAMERA = "http://ns.google.com/photos/1.0/camera/";
    public static final String NS_CONTAINER = "http://ns.google.com/photos/1.0/container/";
    public static final String NS_ITEM = "http://ns.google.com/photos/1.0/container/item/";

    /** The XMP packet (Pixel-style prefixes GCamera / Container / Item — the namespace URIs are what matter, prefixes match real Pixel files). */
    public static String xmp(long mp4Len, long stillUs) {
        if (mp4Len <= 0) throw new IllegalArgumentException("mp4Len");
        long ts = stillUs < 0 ? -1 : stillUs;
        StringBuilder b = new StringBuilder(1400);
        b.append("<?xpacket begin=\"\uFEFF\" id=\"W5M0MpCehiHzreSzNTczkc9d\"?>\n");
        b.append("<x:xmpmeta xmlns:x=\"adobe:ns:meta/\" x:xmptk=\"NovarioN\">\n");
        b.append(" <rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\">\n");
        b.append("  <rdf:Description rdf:about=\"\"\n");
        b.append("    xmlns:GCamera=\"").append(NS_CAMERA).append("\"\n");
        b.append("    xmlns:Container=\"").append(NS_CONTAINER).append("\"\n");
        b.append("    xmlns:Item=\"").append(NS_ITEM).append("\"\n");
        b.append("   GCamera:MotionPhoto=\"1\"\n");
        b.append("   GCamera:MotionPhotoVersion=\"1\"\n");
        b.append("   GCamera:MotionPhotoPresentationTimestampUs=\"").append(ts).append("\"\n");
        b.append("   GCamera:MicroVideo=\"1\"\n");
        b.append("   GCamera:MicroVideoVersion=\"1\"\n");
        b.append("   GCamera:MicroVideoOffset=\"").append(mp4Len).append("\"\n");
        b.append("   GCamera:MicroVideoPresentationTimestampUs=\"").append(ts).append("\">\n");
        b.append("   <Container:Directory>\n");
        b.append("    <rdf:Seq>\n");
        b.append("     <rdf:li rdf:parseType=\"Resource\">\n");
        b.append("      <Container:Item Item:Mime=\"image/jpeg\" Item:Semantic=\"Primary\" Item:Length=\"0\" Item:Padding=\"0\"/>\n");
        b.append("     </rdf:li>\n");
        b.append("     <rdf:li rdf:parseType=\"Resource\">\n");
        b.append("      <Container:Item Item:Mime=\"video/mp4\" Item:Semantic=\"MotionPhoto\" Item:Length=\"").append(mp4Len).append("\"/>\n");
        b.append("     </rdf:li>\n");
        b.append("    </rdf:Seq>\n");
        b.append("   </Container:Directory>\n");
        b.append("  </rdf:Description>\n");
        b.append(" </rdf:RDF>\n");
        b.append("</x:xmpmeta>\n");
        b.append("<?xpacket end=\"w\"?>");
        return b.toString();
    }

    /** Complete APP1 segment (FF E1, length, "http://ns.adobe.com/xap/1.0/\0", packet). */
    public static byte[] app1(String xmp) {
        byte[] id = XMP_ID.getBytes(UTF8), p = xmp.getBytes(UTF8);
        int len = 2 + id.length + 1 + p.length;
        if (len > 65535) throw new IllegalArgumentException("XMP too big");
        byte[] o = new byte[2 + len];
        o[0] = (byte) 0xFF; o[1] = (byte) 0xE1; o[2] = (byte) (len >> 8); o[3] = (byte) len;
        System.arraycopy(id, 0, o, 4, id.length);
        o[4 + id.length] = 0;
        System.arraycopy(p, 0, o, 5 + id.length, p.length);
        return o;
    }

    static int u16(byte[] b, int i) { return ((b[i] & 0xFF) << 8) | (b[i + 1] & 0xFF); }

    static boolean isXmpApp1(byte[] j, int seg) {
        if ((j[seg + 1] & 0xFF) != 0xE1) return false;
        byte[] id = XMP_ID.getBytes(UTF8);
        if (seg + 4 + id.length > j.length) return false;
        for (int k = 0; k < id.length; k++) if (j[seg + 4 + k] != id[k]) return false;
        return true;
    }

    /** Offset just after the EOI marker of the primary JPEG (parses markers up to SOS, then entropy data). -1 when not a valid JPEG. */
    public static int jpegEnd(byte[] j) {
        if (j == null || j.length < 4 || (j[0] & 0xFF) != 0xFF || (j[1] & 0xFF) != 0xD8) return -1;
        int i = 2;
        while (i + 2 <= j.length) {
            if ((j[i] & 0xFF) != 0xFF) return -1;
            int m = j[i + 1] & 0xFF;
            if (m == 0xFF) { i++; continue; }                     // fill byte
            if (m == 0xD9) return i + 2;
            if (m == 0x01 || (m >= 0xD0 && m <= 0xD7)) { i += 2; continue; }
            if (i + 4 > j.length) return -1;
            int len = u16(j, i + 2);
            if (len < 2 || i + 2 + len > j.length) return -1;
            if (m == 0xDA) {                                        // SOS: entropy-coded data until a real marker
                int k = i + 2 + len;
                while (k + 1 < j.length) {
                    if ((j[k] & 0xFF) == 0xFF) {
                        int n = j[k + 1] & 0xFF;
                        if (n == 0x00 || (n >= 0xD0 && n <= 0xD7) || n == 0xFF) { k += (n == 0xFF) ? 1 : 2; continue; }
                        break;                                      // marker (EOI, DHT, next SOS for progressive …)
                    }
                    k++;
                }
                if (k + 1 >= j.length) return -1;
                i = k; continue;
            }
            i += 2 + len;
        }
        return -1;
    }

    /**
     * New JPEG bytes: SOI + leading APP0 (JFIF) / EXIF APP1 kept in place, any existing XMP APP1 dropped, our XMP APP1 inserted after them, rest
     * kept, cut right after EOI (so the video can follow directly). Throws IOException when the input is not a JPEG.
     */
    public static byte[] withXmp(byte[] jpeg, String xmp) throws IOException {
        int end = jpegEnd(jpeg);
        if (end < 0) throw new IOException("not a JPEG");
        byte[] seg = app1(xmp);
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(end + seg.length + 16);
        o.write(jpeg, 0, 2);
        int i = 2; boolean put = false;
        while (i + 4 <= end) {
            int m = jpeg[i + 1] & 0xFF;
            if ((jpeg[i] & 0xFF) != 0xFF || m == 0xDA || m == 0xD9) break;
            int len = u16(jpeg, i + 2);
            boolean app = m >= 0xE0 && m <= 0xEF;
            if (!app && !put) { o.write(seg, 0, seg.length); put = true; }
            if (app && m == 0xE1 && isXmpApp1(jpeg, i)) { i += 2 + len; continue; }   // drop an older XMP
            boolean lead = m == 0xE0 || (m == 0xE1);                   // JFIF / EXIF stay before our XMP
            if (app && !lead && !put) { o.write(seg, 0, seg.length); put = true; }
            o.write(jpeg, i, 2 + len);
            i += 2 + len;
        }
        if (!put) o.write(seg, 0, seg.length);
        o.write(jpeg, i, end - i);
        return o.toByteArray();
    }

    /** True when the first box of the file is 'ftyp' (what every reader checks at fileSize - Length). */
    public static boolean mp4Ok(File mp4) {
        if (mp4 == null || mp4.length() < 16) return false;
        byte[] h = new byte[8];
        try { InputStream in = new FileInputStream(mp4); try { if (in.read(h) != 8) return false; } finally { in.close(); } }
        catch (IOException e) { return false; }
        return h[4] == 'f' && h[5] == 't' && h[6] == 'y' && h[7] == 'p';
    }

    /** Writes the whole Motion Photo to out. Returns total bytes written. */
    public static long write(byte[] jpeg, File mp4, long stillUs, OutputStream out) throws IOException {
        if (!mp4Ok(mp4)) throw new IOException("mp4 missing ftyp");
        long ml = mp4.length();
        byte[] head = withXmp(jpeg, xmp(ml, stillUs));
        out.write(head);
        long n = 0;
        InputStream in = new FileInputStream(mp4);
        try { byte[] b = new byte[65536]; int r; while ((r = in.read(b)) > 0) { out.write(b, 0, r); n += r; } } finally { in.close(); }
        if (n != ml) throw new IOException("mp4 changed while copying");
        return head.length + n;
    }

    /** Display name per the spec's regex ^([^\s/\\][^/\\]*MP)\.(jpg…): "NovarioN_yyyyMMdd_HHmmssSSS.MP.jpg". */
    public static String fileName(long nowMs, java.util.TimeZone tz) {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyyMMdd_HHmmssSSS", java.util.Locale.ROOT);
        if (tz != null) f.setTimeZone(tz);
        return "NovarioN_" + f.format(new java.util.Date(nowMs)) + ".MP.jpg";
    }

    public static boolean nameOk(String n) { return n != null && n.matches("^([^\\s/\\\\][^/\\\\]*MP)\\.(JPG|jpg|JPEG|jpeg|HEIC|heic|AVIF|avif)$"); }

    /** Clamp the still frame time into [0, durUs) or -1 (unset). */
    public static long clampUs(long stillUs, long durUs) {
        if (stillUs < 0) return -1;
        if (durUs > 0 && stillUs >= durUs) return Math.max(0, durUs / 2);
        return stillUs;
    }
}
