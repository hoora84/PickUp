package com.pickup.pickup;

public record ReelView(Long id, Long authorId, String username, String initial,
                       boolean hasPhoto, String time, boolean mine) {}