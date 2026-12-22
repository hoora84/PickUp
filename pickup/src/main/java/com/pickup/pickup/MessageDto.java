package com.pickup.pickup;

public record MessageDto(Long id, boolean mine, String text, boolean delivered, long time) {}