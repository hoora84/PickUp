package com.pickup.pickup;

import java.util.List;

public record StoryGroup(Long authorId, String username, String initial,
                         boolean hasPhoto, boolean mine, List<StoryItem> items) {}