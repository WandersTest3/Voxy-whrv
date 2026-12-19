package me.wanderstest3.voxywhrv;

import java.util.LinkedHashMap;
import java.util.Map;

public final class WhrvChatFilter {
    private static final long WINDOW_MS = 60000L;
    private static final int MAX_PER_WINDOW = 3;
    private static final Map<String, long[]> SEEN = new LinkedHashMap<String, long[]>(64, 0.75f, true){

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, long[]> eldest) {
            return this.size() > 256;
        }
    };

    private WhrvChatFilter() {
    }

    public static synchronized boolean allow(String message) {
        if (message == null) {
            return true;
        }
        String key = message.replaceAll("\\d+", "#");
        int nl = key.indexOf(10);
        if (nl > 0) {
            key = key.substring(0, nl);
        }
        long now = System.currentTimeMillis();
        long[] state = SEEN.get(key);
        if (state == null || now - state[0] > 60000L) {
            SEEN.put(key, new long[]{now, 1L});
            return true;
        }
        state[1] = state[1] + 1L;
        return state[1] <= 3L;
    }
}

