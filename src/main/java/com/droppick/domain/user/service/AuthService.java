package com.droppick.domain.user.service;

import com.droppick.domain.user.entity.User;
import com.droppick.domain.user.repository.UserRepository;
import com.droppick.global.exception.CustomException;
import com.droppick.global.exception.ErrorCode;
import com.droppick.global.security.JwtUtil;
import com.droppick.domain.user.dto.AuthRequest.LoginRequest;
import com.droppick.domain.user.dto.AuthRequest.SignupRequest;
import com.droppick.domain.user.dto.LoginResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Transactional
    public void signup(SignupRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new CustomException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }

        User user = User.builder()
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .nickname(request.nickname())
                .build();

        userRepository.save(user);
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new CustomException(ErrorCode.INVALID_PASSWORD);
        }

        String token = jwtUtil.generateToken(user.getId(), user.getEmail());

        return new LoginResponse(user.getId(), user.getEmail(), user.getNickname(), token);
    }
}
