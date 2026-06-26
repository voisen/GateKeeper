package com.voisen.gatekeeper.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.voisen.gatekeeper.config.AdminProperties;
import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.dto.AdminUserResponse;
import com.voisen.gatekeeper.dto.ChangePasswordRequest;
import com.voisen.gatekeeper.dto.LoginRequest;
import com.voisen.gatekeeper.dto.LoginResponse;
import com.voisen.gatekeeper.dto.SetupRequest;
import com.voisen.gatekeeper.entity.GatewayAdminSession;
import com.voisen.gatekeeper.entity.GatewayAdminUser;
import com.voisen.gatekeeper.exception.LoginRateLimitedException;
import com.voisen.gatekeeper.exception.UnauthorizedException;
import com.voisen.gatekeeper.service.IAdminLoginLogService;
import com.voisen.gatekeeper.mapper.GatewayAdminSessionMapper;
import com.voisen.gatekeeper.security.AdminPasswordEncoder;
import com.voisen.gatekeeper.service.AdminLoginRateLimiter;
import com.voisen.gatekeeper.service.IAdminAuthService;
import com.voisen.gatekeeper.service.IAdminUserService;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.HttpCookie;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.UUID;

/**
 * 管理后台认证服务实现。
 */
@Service
@RequiredArgsConstructor
public class AdminAuthServiceImpl implements IAdminAuthService {

    private static final Logger LOG = LogManager.getLogger(AdminAuthServiceImpl.class);

    private final IAdminUserService adminUserService;
    private final GatewayAdminSessionMapper sessionMapper;
    private final AdminProperties adminProperties;
    private final AdminLoginRateLimiter loginRateLimiter;
    private final AdminPasswordEncoder passwordEncoder;
    private final IAdminLoginLogService loginLogService;


    private static final Logger AUDIT_LOG = LogManager.getLogger("GATEWAY_ADMIN_AUDIT");

    @Override
    @Transactional
    public LoginResult login(LoginRequest request, String clientIp) {
        try {
            loginRateLimiter.checkRateLimit(clientIp);
            loginRateLimiter.recordAttempt(clientIp);
            loginRateLimiter.checkAllowed(clientIp);
        } catch (LoginRateLimitedException e) {
            loginLogService.recordFailure(request.getUsername(), e.getMessage(), clientIp);
            throw e;
        }

        if (adminUserService.isSetupRequired()) {
            loginLogService.recordFailure(request.getUsername(), "Initial setup required", clientIp);
            throw new UnauthorizedException("Initial setup required");
        }
        GatewayAdminUser user = adminUserService.findByUsername(request.getUsername());
        if (user == null || user.getEnabled() == null || user.getEnabled() != 1) {
            loginRateLimiter.onFailure(clientIp);
            AUDIT_LOG.warn("login failed ip={} username={} reason={}", clientIp, request.getUsername(), "Invalid username or password");
            loginLogService.recordFailure(request.getUsername(), "Invalid username or password", clientIp);
            throw new UnauthorizedException("Invalid username or password");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordSalt(), user.getPasswordHash())) {
            loginRateLimiter.onFailure(clientIp);
            AUDIT_LOG.warn("login failed ip={} username={} reason={}", clientIp, request.getUsername(), "Invalid username or password");
            loginLogService.recordFailure(request.getUsername(), "Invalid username or password", clientIp);
            throw new UnauthorizedException("Invalid username or password");
        }
        loginRateLimiter.onSuccess(clientIp);
        LoginResult result = createSessionForUser(user, clientIp);
        loginLogService.recordSuccess(user.getUsername(), clientIp);
        return result;
    }

    @Override
    @Transactional
    public void logout(String token) {
        if (!StringUtils.hasText(token)) {
            return;
        }
        sessionMapper.delete(new LambdaQueryWrapper<GatewayAdminSession>()
                .eq(GatewayAdminSession::getToken, token));
    }

    @Override
    public AdminUserResponse currentUser(String token) {
        AdminSession session = requireSession(token);
        return adminUserService.toResponse(adminUserService.findByIdOrThrow(session.userId()));
    }

    @Override
    @Transactional
    public void changePassword(String token, ChangePasswordRequest request) {
        AdminSession session = requireSession(token);
        adminUserService.changePassword(session.userId(), request);
        logout(token);
    }

    @Override
    public AdminSession requireSession(String token) {
        AdminSession session = getSession(token);
        if (session == null) {
            throw new UnauthorizedException("Login required");
        }
        return session;
    }

    @Override
    public AdminSession getSession(String token) {
        return getSession(token, null);
    }

    @Override
    public AdminSession getSession(String token, String clientIp) {
        if (!StringUtils.hasText(token)) {
            return null;
        }
        GatewayAdminSession session = sessionMapper.selectOne(new LambdaQueryWrapper<GatewayAdminSession>()
                .eq(GatewayAdminSession::getToken, token));
        if (session == null) {
            return null;
        }
        if (adminUserService.isSessionExpired(session.getExpireAt())) {
            sessionMapper.deleteById(session.getId());
            return null;
        }
        GatewayAdminUser user = adminUserService.findByIdOrThrow(session.getUserId());
        if (user.getEnabled() == null || user.getEnabled() != 1) {
            sessionMapper.deleteById(session.getId());
            return null;
        }
        // IP 绑定校验：如果传入 clientIp，检查是否匹配
        if (StringUtils.hasText(clientIp) && StringUtils.hasText(session.getClientIp())
                && !session.getClientIp().equals(clientIp)) {
            LOG.warn("Session IP mismatch: token user={}, storedIp={}, requestIp={}",
                    user.getUsername(), session.getClientIp(), clientIp);
            return null;
        }
        return new AdminSession(session.getUserId(), user.getUsername());
    }

    @Override
    public String extractToken(ServerHttpRequest request) {
        HttpCookie cookie = request.getCookies().getFirst(GatewayConstants.ADMIN_TOKEN_COOKIE);
        if (cookie != null && StringUtils.hasText(cookie.getValue())) {
            return cookie.getValue();
        }
        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(authorization) && authorization.startsWith("Bearer ")) {
            return authorization.substring(7).trim();
        }
        return null;
    }

    @Override
    @Transactional
    public LoginResult setupAndLogin(SetupRequest request, String clientIp) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("Password and confirm password do not match");
        }
        AdminUserResponse user = adminUserService.setupInitialAdmin(
                request.getUsername(), request.getPassword());
        GatewayAdminUser adminUser = adminUserService.findByIdOrThrow(user.getId());
        LoginResult result = createSessionForUser(adminUser, clientIp);
        loginLogService.recordSuccess(adminUser.getUsername(), clientIp);
        return result;
    }

    @Override
    @Transactional
    public int cleanupExpiredSessions() {
        String now = adminUserService.currentTime();
        return sessionMapper.delete(new LambdaQueryWrapper<GatewayAdminSession>()
                .lt(GatewayAdminSession::getExpireAt, now));
    }

    private LoginResult createSessionForUser(GatewayAdminUser user, String clientIp) {
        cleanupExpiredSessions();

        String token = UUID.randomUUID().toString().replace("-", "");
        long expireSeconds = Duration.ofHours(adminProperties.getTokenExpireHours()).toSeconds();

        GatewayAdminSession session = new GatewayAdminSession();
        session.setToken(token);
        session.setUserId(user.getId());
        session.setClientIp(clientIp);
        session.setExpireAt(adminUserService.sessionExpireAt(adminProperties.getTokenExpireHours()));
        session.setCreatedAt(adminUserService.currentTime());
        sessionMapper.insert(session);

        LoginResponse response = LoginResponse.builder()
                .token(token)
                .expireInSeconds(expireSeconds)
                .user(adminUserService.toResponse(user))
                .build();
        return new LoginResult(token, response);
    }
}
