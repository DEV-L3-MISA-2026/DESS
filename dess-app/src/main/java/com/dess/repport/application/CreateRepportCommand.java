package com.dess.repport.application;

public record CreateRepportCommand(
    String userId,
    String content
) {}
