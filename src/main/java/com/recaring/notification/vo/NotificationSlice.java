package com.recaring.notification.vo;

import java.util.List;

public record NotificationSlice(
        List<NotificationItem> items,
        Long nextCursor,
        boolean hasNext
) {
    public static NotificationSlice of(List<NotificationItem> fetched, int size) {
        boolean hasNext = fetched.size() > size;
        List<NotificationItem> items = hasNext ? List.copyOf(fetched.subList(0, size)) : fetched;
        Long nextCursor = hasNext ? items.getLast().id() : null;
        return new NotificationSlice(items, nextCursor, hasNext);
    }
}
