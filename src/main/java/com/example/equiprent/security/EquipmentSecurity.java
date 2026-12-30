package com.example.equiprent.security;

import java.nio.charset.StandardCharsets;
import com.example.equiprent.dto.EquipmentDto.Account;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

// https://velog.io/@rlawlxo1234/Bcrypt-해싱에-대해-알아보자
@Component
public class EquipmentSecurity {
    private static final String ACCOUNT = "account";
    // 해시 비교.
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();

    // 로그인에 성공.
    public void startSession(HttpServletRequest request, Account account) {
        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        request.getSession().setAttribute(ACCOUNT, account);
    }

    // 로그인 정보가 없으면 401을 돌려준다.
    public Account requireLogin(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(ACCOUNT) == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인해주세요.");
        }
        return (Account) session.getAttribute(ACCOUNT);
    }

    // 일반 사용자면 403을 돌려준다.
    public void requireAdmin(HttpServletRequest request) {
        if (!requireLogin(request).admin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "관리자만 할 수 있어요.");
        }
    }

    // 로그인 상태를 확인한 다음 현재 세션을 종료해서 로그아웃한다.
    public void endSession(HttpServletRequest request) {
        requireLogin(request);
        request.getSession(false).invalidate();
    }

    // 새 비밀번호가 8자 이상 BCrypt 해시를 만든다.
    public String hashPassword(String password) {
        if (password == null || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "비밀번호를 8자 이상, 72바이트 이하로 입력해주세요.");
        }
        return passwords.encode(password);
    }

    // 입력한 비밀번호를 저장된 해시와 비교.
    public boolean matchesPassword(String password, String hash) {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length <= 72
                && passwords.matches(password, hash);
    }

    @Bean
    Filter requireActionHeader() {
        return (request, response, next) -> {
            HttpServletRequest http = (HttpServletRequest) request;
            if (http.getRequestURI().startsWith("/api/") && http.getMethod().equals("POST")
                    && !"1".equals(http.getHeader("X-Equip-Action"))) {
                HttpServletResponse rejected = (HttpServletResponse) response;
                rejected.setStatus(403);
                rejected.setContentType("application/json");
                rejected.getWriter().write("{\"message\":\"Action header required.\"}");
                return;
            }
            next.doFilter(request, response);
        };
    }
}
