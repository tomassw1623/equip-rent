package com.example.equiprent.controller;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import com.example.equiprent.dto.EquipmentDto.Account;
import com.example.equiprent.dto.EquipmentDto.Credentials;
import com.example.equiprent.dto.EquipmentDto.NewEquipment;
import com.example.equiprent.dto.EquipmentDto.RepairNote;
import com.example.equiprent.security.EquipmentSecurity;
import com.example.equiprent.service.EquipmentService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

// https://velog.io/@uhae451/Spring-요청-처리-흐름
@RestController
@RequestMapping("/api")
public class EquipmentController {
    private final EquipmentService service;

    private final EquipmentSecurity security;

    // Spring이 연결해 준 서비스와 시큐리티를 받아서 저장.
    public EquipmentController(EquipmentService service, EquipmentSecurity security) {
        this.service = service;
        this.security = security;
    }


    // 가입 요청을 받아 아이디를 확인하고, 계정 등록은 서비스에 맡김.
    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    void signup(@RequestBody Credentials input) {
        service.signup(loginId(input.loginId()), input.password());
    }

    // 아이디와 비밀번호를 서비스에서 확인하고, 성공하면 로그인 세션을 생성.
    @PostMapping("/login")
    Account login(@RequestBody Credentials input, HttpServletRequest request) {
        Account account = service.login(loginId(input.loginId()), input.password());
        security.startSession(request, account);
        return account;
    }

    // 새로고침할 때도 계정정보 고정.
    @GetMapping("/session")
    Account session(HttpServletRequest request) {
        return security.requireLogin(request);
    }

    // 현재 로그인 세션을 종료.
    @PostMapping("/logout")
    void logout(HttpServletRequest request) {
        security.endSession(request);
    }

    // 관리자 권한 대기.
    @GetMapping("/users/pending")
    List<Map<String, Object>> pendingUsers(HttpServletRequest request) {
        security.requireAdmin(request);
        return service.pendingUsers();
    }

    // 관리자 권한 승인.
    @PostMapping("/users/{id}/approve")
    void approve(@PathVariable long id, HttpServletRequest request) {
        security.requireAdmin(request);
        service.approve(id);
    }

    // 로그인한 계정 기준으로 장비 목록과 반납 가능 여부.
    @GetMapping("/equipment")
    List<Map<String, Object>> equipment(HttpServletRequest request) {
        return service.list(security.requireLogin(request));
    }

    // 관리자 권한과 입력값을 확고.
    @PostMapping("/equipment")
    @ResponseStatus(HttpStatus.CREATED)
    void register(@RequestBody NewEquipment input, HttpServletRequest request) {
        security.requireAdmin(request);
        String assetNo = required(input.assetNo(), 20).toUpperCase(Locale.ROOT);
        service.register(required(assetNo, 20), required(input.name(), 40));
    }

    // 로그인한 사용자 ID와 주소에 들어온 장비 ID를 서비스에 넘겨 대여를 요청한다.
    @PostMapping("/equipment/{id}/rent")
    void rent(@PathVariable long id, HttpServletRequest request) {
        service.rent(id, security.requireLogin(request).id());
    }

    // 장비 ID와 로그인 계정을 서비스에 넘김.
    @PostMapping("/equipment/{id}/return")
    void giveBack(@PathVariable long id, HttpServletRequest request) {
        service.giveBack(id, security.requireLogin(request));
    }

    // 관리자 권한과 수리
    @PostMapping("/equipment/{id}/repair")
    void repair(@PathVariable long id, @RequestBody RepairNote input, HttpServletRequest request) {
        security.requireAdmin(request);
        service.repair(id, required(input.note(), 200));
    }

    // 관리자 권한을 확인하고 수리를 완료.
    @PostMapping("/equipment/{id}/finish-repair")
    void finishRepair(@PathVariable long id, HttpServletRequest request) {
        security.requireAdmin(request);
        service.finishRepair(id);
    }

    // 아이디의 문자와 길이를 확인한다.
    private static String loginId(String input) {
        String id = required(input, 20).toLowerCase(Locale.ROOT);
        if (!id.matches("[a-z0-9._-]{3,20}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "아이디는 영문, 숫자, 점, 밑줄, 하이픈으로 3~20자 입력해주세요.");
        }
        return id;
    }

    // 입력값이 비었거나 너무 길면 400 오류.
    private static String required(String input, int max) {
        if (input == null || input.isBlank() || input.strip().length() > max) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "입력값과 최대 길이를 확인해주세요.");
        }
        return input.strip();
    }

    // 요청 처리 예외 처리.
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> showError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode())
                .body(Map.of("message", error.getReason()));
    }
}

