package com.pickup.pickup;

public record NotificationItem(String type, Long userId, String username,
                               String initial, boolean hasPhoto, long count) {}