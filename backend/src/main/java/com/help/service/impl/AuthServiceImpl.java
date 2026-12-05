package com.help.service.impl;

import com.help.common.BusinessException;
import com.help.common.ErrorCode;
import com.help.dto.auth.LoginRequest;
import com.help.dto.auth.RegisterRequest;
import com.help.dto.auth.TokenResponse;
import com.help.dto.auth.UserSummary;
import com.help.entity.Region;
import com.help.entity.User;
import com.help.mapper.RegionMapper;
import com.help.mapper.RoleMapper;
import com.help.mapper.UserMapper;
import com.help.security.JwtTokenProvider;
import com.help.security.SecurityUtils;
import com.help.security.UserPrincipal;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuthServiceImpl implements com.help.service.AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final RegionMapper regionMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthServiceImpl(UserMapper userMapper,
                           RoleMapper roleMapper,
                           RegionMapper regionMapper,
                           PasswordEncoder passwordEncoder,
                           AuthenticationManager authenticationManager,
                           JwtTokenProvider jwtTokenProvider) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.regionMapper = regionMapper;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    @Transactional
    public TokenResponse register(RegisterRequest request) {
        String username = request.getUsername().trim();
        if (userMapper.countByUsername(username) > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_OPERATION, "用户名已存在");
        }

        String email = normalize(request.getEmail());
        if (email != null && userMapper.countByEmail(email) > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_OPERATION, "邮箱已被使用");
        }
        String phone = normalize(request.getPhone());
        if (phone != null && userMapper.countByPhone(phone) > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_OPERATION, "手机号已被使用");
        }
        if (request.getRegionId() != null) {
            Region region = regionMapper.findById(request.getRegionId());
            if (region == null) {
                throw new BusinessException(ErrorCode.INVALID_PARAM, "所在社区不存在");
            }
        }

        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setNickname(request.getNickname().trim());
        user.setEmail(email);
        user.setPhone(phone);
        user.setRegionId(request.getRegionId());
        user.setServiceModePref("BOTH");
        user.setStatus("ACTIVE");
        userMapper.insert(user);

        Long userRoleId = roleMapper.findIdByCode("USER");
        if (userRoleId == null) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "系统角色未初始化");
        }
        userMapper.insertUserRole(user.getId(), userRoleId);
        userMapper.updateLastLogin(user.getId(), LocalDateTime.now());

        log.info("New user registered, userId={}", user.getId());
        List<String> roles = List.of("USER");
        return buildTokenResponse(user, roles);
    }

    @Override
    public TokenResponse login(LoginRequest request) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername().trim(), request.getPassword()));
        } catch (DisabledException ex) {
            throw new BusinessException(ErrorCode.ACCOUNT_DISABLED);
        } catch (AuthenticationException ex) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }

        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        userMapper.updateLastLogin(principal.getId(), LocalDateTime.now());
        User user = userMapper.findById(principal.getId());
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return buildTokenResponse(user, principal.getRoleCodes());
    }

    @Override
    public TokenResponse refresh(String refreshToken) {
        Claims claims;
        try {
            claims = jwtTokenProvider.parse(refreshToken);
        } catch (ExpiredJwtException ex) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "刷新凭证无效");
        }

        if (!JwtTokenProvider.TYPE_REFRESH.equals(jwtTokenProvider.getType(claims))) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "请使用刷新令牌");
        }
        String username = jwtTokenProvider.getUsername(claims);
        User user = userMapper.findByUsername(username);
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.ACCOUNT_DISABLED);
        }
        List<String> roles = userMapper.findRoleCodesByUserId(user.getId());
        return buildTokenResponse(user, roles);
    }

    @Override
    public UserSummary currentUser() {
        UserPrincipal principal = SecurityUtils.currentUser();
        User user = userMapper.findById(principal.getId());
        return UserSummary.builder()
                .id(principal.getId())
                .username(principal.getUsername())
                .nickname(user == null ? principal.getNickname() : user.getNickname())
                .avatarUrl(user == null ? null : user.getAvatarUrl())
                .roles(principal.getRoleCodes())
                .build();
    }

    private TokenResponse buildTokenResponse(User user, List<String> roles) {
        String accessToken = jwtTokenProvider.generateAccessToken(user, roles);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user, roles);
        return TokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getAccessTokenExpirationSeconds())
                .user(UserSummary.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .nickname(user.getNickname())
                        .avatarUrl(user.getAvatarUrl())
                        .roles(roles)
                        .build())
                .build();
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
