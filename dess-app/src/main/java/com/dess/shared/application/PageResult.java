package com.dess.shared.application;

import java.util.List;
import java.util.Objects;

/**
 * One page of a longer result list.
 *
 * <p>The page number is one-based. A result with no rows still reports page one
 * of one, so a caller can render a stable label. Ask {@link #beyondEnd()} when
 * the request asked for a page after the last one.</p>
 *
 * @param items rows on this page
 * @param page one-based page number requested
 * @param pageSize maximum number of rows on a page
 * @param totalItems number of rows that match the filter
 * @param <T> row type
 */
public record PageResult<T>(List<T> items, int page, int pageSize, long totalItems)
{
    public PageResult
    {
        items = List.copyOf(Objects.requireNonNull(items, "items is required"));
        if (page < 1)
        {
            throw new IllegalArgumentException("page must be positive");
        }
        if (pageSize < 1)
        {
            throw new IllegalArgumentException("pageSize must be positive");
        }
        if (totalItems < 0)
        {
            throw new IllegalArgumentException("totalItems cannot be negative");
        }
    }

    /**
     * @return the last page number, at least one
     */
    public int totalPages()
    {
        return (int) Math.max(1, (totalItems + pageSize - 1) / pageSize);
    }

    /**
     * @return true when a previous page exists
     */
    public boolean hasPrevious()
    {
        return page > 1;
    }

    /**
     * @return true when a later page exists
     */
    public boolean hasNext()
    {
        return page < totalPages();
    }

    /**
     * @return true when the requested page is after the last page
     */
    public boolean beyondEnd()
    {
        return page > totalPages();
    }

    /**
     * @return index of the first row of the page in the full result
     */
    public int offset()
    {
        return (page - 1) * pageSize;
    }

    /**
     * Paginates a list already held in memory.
     *
     * <p>This keeps in-memory fakes and small lists working; a database-backed
     * service should ask the repository for the page directly.</p>
     *
     * @param all full result list
     * @param page one-based page number requested
     * @param pageSize maximum number of rows on a page
     * @return the requested page
     */
    public static <T> PageResult<T> of(List<T> all, int page, int pageSize)
    {
        Objects.requireNonNull(all, "all is required");
        PageResult<T> empty = new PageResult<>(List.of(), page, pageSize, all.size());
        if (empty.beyondEnd())
        {
            return empty;
        }
        int from = Math.min(all.size(), empty.offset());
        int to = Math.min(all.size(), from + pageSize);
        return new PageResult<>(all.subList(from, to), page, pageSize, all.size());
    }
}
