package com.example.equiprent.dto;

// https://velog.io/@uhae451/Spring-요청-처리-흐름
public final class EquipmentDto {
    private EquipmentDto() {}

    // 아이디/비밀번호
    public record Credentials(String loginId, String password) {}
    // 장비명
    public record NewEquipment(String assetNo, String name) {}
    // 수리/수리 내용
    public record RepairNote(String note) {}
    // 로그인 계정 세션 저장
    public record Account(long id, String loginId, boolean admin) {}
}
