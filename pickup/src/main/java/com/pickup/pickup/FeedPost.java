package com.pickup.pickup;

public record FeedPost(Long id, Long authorId, String username, String initial,
                       boolean authorHasPhoto, String title, String text,
                       String topic, boolean hasImage, String time,
                       long likes, boolean liked, long comments, boolean saved) {}