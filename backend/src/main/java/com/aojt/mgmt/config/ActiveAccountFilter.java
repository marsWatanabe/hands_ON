package com.aojt.mgmt.config;

import com.aojt.mgmt.model.User;
import com.aojt.mgmt.repository.user.UserRepository;
import com.aojt.mgmt.service.jwt.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** 保護APIでアクセストークンと現在のアカウント状態を照合する。 */
@Component
public class ActiveAccountFilter extends OncePerRequestFilter {

    private static final String AUTH_PATH_PREFIX = "/api/v1/auth/";
    private static final String MSG_INVALID_ACCOUNT_TOKEN = "アカウントの状態が変更されたため、再ログインが必要です。";

    private final UserRepository userRepository;
    private final SecurityErrorHandlers errorHandlers;

    /**
     * フィルターを生成する。
     *
     * @param userRepository アカウント参照先
     * @param errorHandlers 認証エラー応答ハンドラ
     */
    public ActiveAccountFilter(UserRepository userRepository, SecurityErrorHandlers errorHandlers) {
        this.userRepository = userRepository;
        this.errorHandlers = errorHandlers;
    }

    /** 認証APIはトークンの発行・更新処理自身が検証するため対象外にする。 */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith(AUTH_PATH_PREFIX);
    }

    /** 現在のアカウント状態と一致するアクセストークンだけを後段へ渡す。 */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication
                && !isCurrentAccessToken(jwtAuthentication)) {
            SecurityContextHolder.clearContext();
            errorHandlers.commence(
                    request, response, new BadCredentialsException(MSG_INVALID_ACCOUNT_TOKEN));
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean isCurrentAccessToken(JwtAuthenticationToken authentication) {
        String tokenType = authentication.getToken().getClaimAsString(JwtService.CLAIM_TOKEN_TYPE);
        Number tokenVersion = authentication.getToken().getClaim(JwtService.CLAIM_TOKEN_VERSION);
        if (!JwtService.TYPE_ACCESS.equals(tokenType) || tokenVersion == null) {
            return false;
        }
        return userRepository
                .findByEmailAndDeleteFlag(authentication.getName(), User.NOT_DELETED)
                .filter(user -> user.getTokenVersion() == tokenVersion.intValue())
                .isPresent();
    }
}
