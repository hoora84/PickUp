package com.pickup.pickup;

public record CommentView(Long id, Long userId, String username, String initial,
                          boolean hasPhoto, String text, String time,
                          boolean canDelete, Long parentId,
                          long likes, boolean liked) {}