package com.help.common;

public final class CacheKeys {

    public static final String CATEGORIES = "help:category:all";
    public static final String ANNOUNCEMENTS = "help:announcement:published";
    public static final String STATS = "help:stats:overview";
    public static final String REQUEST_DETAIL_PREFIX = "help:request:detail:";

    private CacheKeys() {
    }

    public static String requestDetail(Long requestId) {
        return REQUEST_DETAIL_PREFIX + requestId;
    }
}
