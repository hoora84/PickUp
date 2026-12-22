package com.pickup.pickup;

public record MessageDto(Long id, String cid, boolean mine, String text,
                         boolean delivered, long time, boolean edited, boolean deleted) {}