package com.droppick.domain.user.dto;

public record LoginResponse(
        Long userId,
        String email,
        String nickname,
        String accessToken
) {}
