package com.voisen.gatekeeper.service.impl;

import com.voisen.gatekeeper.security.AdminPasswordEncoder;
import com.voisen.gatekeeper.security.AdminPasswordEncoder.EncodedPassword;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.voisen.gatekeeper.dto.AdminUserCreateRequest;
import com.voisen.gatekeeper.dto.AdminUserResponse;
import com.voisen.gatekeeper.dto.AdminUserUpdateRequest;
import com.voisen.gatekeeper.dto.ChangePasswordRequest;
import com.voisen.gatekeeper.dto.ResetPasswordRequest;
import com.voisen.gatekeeper.entity.GatewayAdminSession;
import com.voisen.gatekeeper.entity.GatewayAdminUser;
import com.voisen.gatekeeper.mapper.GatewayAdminSessionMapper;
import com.voisen.gatekeeper.mapper.GatewayAdminUserMapper;
import com.voisen.gatekeeper.service.IAdminUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 管理后台用户服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements IAdminUserService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final GatewayAdminUserMapper userMapper;
    private final GatewayAdminSessionMapper sessionMapper;
    private final AdminPasswordEncoder passwordEncoder;

    @Override
    public boolean isSetupRequired() {
        Long count = userMapper.selectCount(new LambdaQueryWrapper<>());
        return count == null || count == 0;
    }

    @Override
    @Transactional
    public synchronized AdminUserResponse setupInitialAdmin(String username, String password) {
        if (!isSetupRequired()) {
            throw new IllegalStateException("Setup already completed");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<GatewayAdminUser>()
                .eq(GatewayAdminUser::getUsername, username)) > 0) {
            throw new IllegalArgumentException("Username already exists: " + username);
        }
        GatewayAdminUser user = new GatewayAdminUser();
        user.setUsername(username);
        applyPassword(user, password);
        user.setEnabled(1);
        user.setCreatedAt(currentTime());
        user.setUpdatedAt(currentTime());
        userMapper.insert(user);
        log.info("Initial admin user created: {}", username);
        return toResponse(user);
    }

    @Override
    public List<AdminUserResponse> listUsers() {
        return userMapper.selectList(new LambdaQueryWrapper<GatewayAdminUser>()
                        .orderByAsc(GatewayAdminUser::getId))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public AdminUserResponse getUser(Long id) {
        return toResponse(findByIdOrThrow(id));
    }

    @Override
    @Transactional
    public AdminUserResponse createUser(AdminUserCreateRequest request) {
        if (userMapper.selectCount(new LambdaQueryWrapper<GatewayAdminUser>()
                .eq(GatewayAdminUser::getUsername, request.getUsername())) > 0) {
            throw new IllegalArgumentException("Username already exists: " + request.getUsername());
        }
        GatewayAdminUser user = new GatewayAdminUser();
        user.setUsername(request.getUsername());
        applyPassword(user, request.getPassword());
        user.setEnabled(Boolean.FALSE.equals(request.getEnabled()) ? 0 : 1);
        user.setCreatedAt(currentTime());
        user.setUpdatedAt(currentTime());
        userMapper.insert(user);
        return toResponse(user);
    }

    @Override
    @Transactional
    public AdminUserResponse updateUser(Long id, AdminUserUpdateRequest request) {
        GatewayAdminUser user = findByIdOrThrow(id);
        if (request.getEnabled() != null) {
            if (Boolean.FALSE.equals(request.getEnabled()) && isInitialAdmin(id)) {
                throw new IllegalArgumentException("Initial admin user cannot be disabled");
            }
            user.setEnabled(Boolean.TRUE.equals(request.getEnabled()) ? 1 : 0);
        }
        user.setUpdatedAt(currentTime());
        userMapper.updateById(user);
        if (request.getEnabled() != null && request.getEnabled() == Boolean.FALSE) {
            invalidateUserSessions(id);
        }
        return toResponse(userMapper.selectById(id));
    }

    @Override
    @Transactional
    public void deleteUser(Long id, Long currentUserId) {
        if (id.equals(currentUserId)) {
            throw new IllegalArgumentException("Cannot delete current logged-in user");
        }
        if (isInitialAdmin(id)) {
            throw new IllegalArgumentException("Initial admin user cannot be deleted");
        }
        Long total = userMapper.selectCount(new LambdaQueryWrapper<>());
        if (total != null && total <= 1) {
            throw new IllegalArgumentException("At least one admin user must remain");
        }
        invalidateUserSessions(id);
        userMapper.deleteById(id);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        GatewayAdminUser user = findByIdOrThrow(userId);
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordSalt(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Old password is incorrect");
        }
        updatePassword(user, request.getNewPassword());
    }

    @Override
    @Transactional
    public void resetPassword(Long userId, ResetPasswordRequest request) {
        if (isInitialAdmin(userId)) {
            throw new IllegalArgumentException("Initial admin password cannot be reset; please use change password instead");
        }
        GatewayAdminUser user = findByIdOrThrow(userId);
        updatePassword(user, request.getNewPassword());
    }

    @Override
    public GatewayAdminUser findByUsername(String username) {
        return userMapper.selectOne(new LambdaQueryWrapper<GatewayAdminUser>()
                .eq(GatewayAdminUser::getUsername, username));
    }

    @Override
    public GatewayAdminUser findByIdOrThrow(Long id) {
        GatewayAdminUser user = userMapper.selectById(id);
        if (user == null) {
            throw new IllegalArgumentException("User not found: " + id);
        }
        return user;
    }

    @Override
    public void invalidateUserSessions(Long userId) {
        sessionMapper.delete(new LambdaQueryWrapper<GatewayAdminSession>()
                .eq(GatewayAdminSession::getUserId, userId));
    }

    @Override
    public AdminUserResponse toResponse(GatewayAdminUser user) {
        return AdminUserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .enabled(user.getEnabled() != null && user.getEnabled() == 1)
                .initialAdmin(isInitialAdmin(user.getId()))
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }

    @Override
    public boolean isSessionExpired(String expireAt) {
        if (!StringUtils.hasText(expireAt)) {
            return true;
        }
        return parseTime(expireAt).isBefore(LocalDateTime.now());
    }

    @Override
    public String sessionExpireAt(int hours) {
        return LocalDateTime.now().plusHours(hours).format(TIME_FORMAT);
    }

    @Override
    public String currentTime() {
        return LocalDateTime.now().format(TIME_FORMAT);
    }

    private boolean isInitialAdmin(Long userId) {
        if (userId == null) {
            return false;
        }
        GatewayAdminUser first = userMapper.selectOne(new LambdaQueryWrapper<GatewayAdminUser>()
                .orderByAsc(GatewayAdminUser::getId)
                .last("LIMIT 1"));
        return first != null && userId.equals(first.getId());
    }

    private void updatePassword(GatewayAdminUser user, String clientDigest) {
        applyPassword(user, clientDigest);
        user.setUpdatedAt(currentTime());
        userMapper.updateById(user);
        invalidateUserSessions(user.getId());
    }

    private void applyPassword(GatewayAdminUser user, String clientDigest) {
        EncodedPassword encoded = passwordEncoder.encode(clientDigest);
        user.setPasswordSalt(encoded.salt());
        user.setPasswordHash(encoded.hash());
    }

    private LocalDateTime parseTime(String value) {
        return LocalDateTime.parse(value, TIME_FORMAT);
    }
}
