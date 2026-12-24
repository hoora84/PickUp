package com.pickup.pickup;

public record PostView(Long id, String title, String text, String topic,
                       boolean hasImage, String time) {}