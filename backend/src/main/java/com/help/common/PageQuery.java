package com.help.common;

/**
 * 统一分页参数，限制单页最大 50 条，避免恶意大分页拖慢数据库。
 */
public class PageQuery {

    private static final int MAX_SIZE = 50;

    private int page;
    private int size;

    public PageQuery() {
    }

    public PageQuery(int page, int size) {
        this.page = page;
        this.size = size;
    }

    public static PageQuery of(Integer page, Integer size) {
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : Math.min(size, MAX_SIZE);
        return new PageQuery(p, s);
    }

    public int getOffset() {
        return (page - 1) * size;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }
}
