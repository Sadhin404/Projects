package com.shadhinkhan.avro2bijoy;

/**
 * Unicode (Avro) Bangla -> Bijoy ANSI converter.
 * Faithful Java port of the open-source Uni2Bijoy reference algorithm
 * (MS-Jahan/unicode2bijoy, itself a port of the classic Uni2Bijoy logic).
 * Tables live in BijoyData (auto-generated from the reference).
 */
public final class BijoyConverter {

    private BijoyConverter() {}

    // ---------------- character classes (by code point) ----------------

    private static boolean isPreKar(int c) {
        return c == 0x09BF || c == 0x09C8 || c == 0x09C7; // ি ৈ ে
    }

    private static boolean isPostKar(int c) {
        return c == 0x09BE || c == 0x09CB || c == 0x09CC || c == 0x09D7
                || c == 0x09C1 || c == 0x09C2 || c == 0x09C0 || c == 0x09C3; // া ো ৌ ৗ ু ূ ী ৃ
    }

    private static boolean isBanjonborno(int c) {
        switch (c) {
            case 0x0995: case 0x0996: case 0x0997: case 0x0998: case 0x0999: // ক খ গ ঘ ঙ
            case 0x099A: case 0x099B: case 0x099C: case 0x099D: case 0x099E: // চ ছ জ ঝ ঞ
            case 0x099F: case 0x09A0: case 0x09A1: case 0x09A2: case 0x09A3: // ট ঠ ড ঢ ণ
            case 0x09A4: case 0x09A5: case 0x09A6: case 0x09A7: case 0x09A8: // ত থ দ ধ ন
            case 0x09AA: case 0x09AB: case 0x09AC: case 0x09AD: case 0x09AE: // প ফ ব ভ ম
            case 0x09AF: case 0x09B0: case 0x09B2:                            // য র ল
            case 0x09B6: case 0x09B7: case 0x09B8: case 0x09B9:               // শ ষ স হ
            // NOTE: ড়/ঢ়/য় (U+09DC/U+09DD/U+09DF) are intentionally NOT included —
            // in the reference implementation those literals are decomposed (ড+়),
            // so a single precomposed char never matches. Replicated for identical output.
            case 0x09CE:                                                      // ৎ
            case 0x0982: case 0x0983: case 0x0981:                            // ং ঃ ঁ
                return true;
            default:
                return false;
        }
    }

    private static boolean isHalant(int c) {
        return c == 0x09CD; // ্
    }

    /** Sentinel-based char access mirroring the reference's mbCharAt (None when out of range). */
    private static int at(int[] a, int i) {
        return (i >= 0 && i < a.length) ? a[i] : -1;
    }

    private static int[] slice(int[] a, int from, int to) {
        int f = Math.max(0, Math.min(from, a.length));
        int t = Math.max(f, Math.min(to, a.length));
        int[] r = new int[t - f];
        System.arraycopy(a, f, r, 0, t - f);
        return r;
    }

    private static int[] concat(int[]... parts) {
        int n = 0;
        for (int[] p : parts) n += p.length;
        int[] r = new int[n];
        int o = 0;
        for (int[] p : parts) {
            System.arraycopy(p, 0, r, o, p.length);
            o += p.length;
        }
        return r;
    }

    // ---------------- rearrangement (port of reArranceUnicodeTextForASCI) ----------------

    private static int[] reArrange(int[] s) {
        int cY = 0;
        int i = 0;
        while (i < s.length) {
            // Pre-kar: move ি/ে/ৈ before the consonant cluster it belongs to
            if (isPreKar(at(s, i))) {
                int j = 1;
                while (isBanjonborno(at(s, i - j))) {
                    if ((i - j) < 0) break;
                    if ((i - j) <= cY) break;
                    if (isHalant(at(s, i - j - 1))) {
                        j += 2;
                    } else {
                        break;
                    }
                }
                s = concat(slice(s, 0, i - j), new int[]{s[i]}, slice(s, i - j, i), slice(s, i + 1, s.length));
                cY = i + 1;
                continue;
            }

            // Reph: র্ moves after the following consonant cluster
            if (i < s.length - 1 && isHalant(at(s, i)) && at(s, i - 1) == 0x09B0 && !isHalant(at(s, i - 2))) {
                int j = 1;
                int aZ = 0;
                while (true) {
                    if (isBanjonborno(at(s, i + j)) && isHalant(at(s, i + j + 1))) {
                        j += 2;
                    } else if (isBanjonborno(at(s, i + j)) && isPreKar(at(s, i + j + 1))) {
                        aZ = 1;
                        break;
                    } else {
                        break;
                    }
                }
                s = concat(
                        slice(s, 0, i - 1),
                        slice(s, i + j + 1, i + j + aZ + 1),
                        slice(s, i + 1, i + j + 1),
                        new int[]{at(s, i - 1), at(s, i)},
                        slice(s, i + j + aZ + 1, s.length));
                i += (j + aZ);
                cY = i + 1;
                continue;
            }

            i += 1;
        }
        return s;
    }

    // ---------------- main conversion ----------------

    public static String convert(String src) {
        if (src == null || src.isEmpty()) return src;

        String s = BijoyData.GUARD + src;

        for (String[] p : BijoyData.PRE_REPLACE) {
            s = s.replace(p[0], p[1]);
        }

        int[] cps = reArrange(s.codePoints().toArray());
        s = new String(cps, 0, cps.length);

        for (String[] p : BijoyData.MAP) {
            s = s.replace(p[0], p[1]);
        }

        int[] out = s.codePoints().toArray();
        if (out.length > 0 && out[out.length - 1] == 0x00A9) { // trailing ©
            out = slice(out, 0, out.length - 1);
            s = new String(out, 0, out.length);
        }

        s = s.replace("q\u2021", "\u2021q");
        s = s.replace("o\u2021", "\u2021o");

        out = s.codePoints().toArray();
        int i = 0;
        while (i < out.length) {
            if (out[i] == 0x00A9 && i + 1 < out.length) { // © swaps one step right
                int t = out[i];
                out[i] = out[i + 1];
                out[i + 1] = t;
                i += 2;
            } else {
                i += 1;
            }
        }

        if (out.length >= 2) {
            out = slice(out, 2, out.length); // strip the guard's output
        }
        return new String(out, 0, out.length);
    }

    /** True when the text contains at least one Bengali Unicode character. */
    public static boolean hasBangla(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            if (cp >= 0x0980 && cp <= 0x09FE) return true;
            i += Character.charCount(cp);
        }
        return false;
    }
}
