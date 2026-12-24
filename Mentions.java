package com.custommusic.island;

import java.util.Locale;

/** Decides whether a chat line is addressed to the player. */
public final class Mentions {
    private Mentions() {}

    /**
     * @param fromPlayerChat true for signed player chat, false for server messages
     * @param keywords       extra words, separated by commas
     */
    public static boolean isMention(String text, String nick, String keywords, boolean fromPlayerChat) {
        if (text == null || nick == null || nick.isEmpty()) return false;
        String low = text.toLowerCase(Locale.ROOT);
        String me = nick.toLowerCase(Locale.ROOT);

        // Private messages ("X whispers to you: ...").
        if (low.contains("whispers to you") || low.contains("шепчет вам") || low.contains("-> me]")
                || low.contains("-> я]")) {
            return true;
        }

        int cut = separator(low);
        // Server lines without a "name: text" shape are joins, deaths and so on - not mentions.
        if (cut < 0 && !fromPlayerChat) return false;
        String head = cut < 0 ? "" : low.substring(0, cut);
        String body = cut < 0 ? low : low.substring(cut + 1);
        if (word(head, me)) return false; // our own message
        if (word(body, me)) return true;
        if (keywords != null) {
            for (String k : keywords.toLowerCase(Locale.ROOT).split(",")) {
                if (!k.trim().isEmpty() && word(body, k.trim())) return true;
            }
        }
        return false;
    }

    private static int separator(String s) {
        int best = -1;
        for (String sep : new String[]{": ", "» ", "> ", "➜ ", "→ "}) {
            int i = s.indexOf(sep);
            if (i >= 0 && (best < 0 || i < best)) best = i;
        }
        return best;
    }

    private static boolean word(String text, String w) {
        for (int i = text.indexOf(w); i >= 0; i = text.indexOf(w, i + 1)) {
            boolean left = i == 0 || !Character.isLetterOrDigit(text.charAt(i - 1)) && text.charAt(i - 1) != '_';
            int e = i + w.length();
            boolean right = e >= text.length() || !Character.isLetterOrDigit(text.charAt(e)) && text.charAt(e) != '_';
            if (left && right) return true;
        }
        return false;
    }
}
