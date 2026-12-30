package com.example.equiprent.repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import com.example.equiprent.dto.EquipmentDto.Account;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

// https://mybatis.org/mybatis-3/sqlmap-xml.html
@Mapper
public interface EquipmentRepository {
    record LoginRow(Account account, String hash, boolean approved) {}
    record UserRow(long id, String loginId, boolean admin, String hash, boolean approved) {}

    // 기존 admin이 있으면 유지하고, 없을 때만 만듬.
    void insertFirstAdmin(@Param("passwordHash") String passwordHash);

    // 새 일반 사용자를 승인 대기로 저장.
    void insertUser(@Param("loginId") String loginId, @Param("passwordHash") String passwordHash);

    // SQL 결과에서 로그인에 쓸 데이터만 묶어 서비스로 넘김.
    default Optional<LoginRow> findUser(String loginId) {
        UserRow row = selectUser(loginId);
        if (row == null) {
            return Optional.empty();
        }
        Account account = new Account(row.id(), row.loginId(), row.admin());
        return Optional.of(new LoginRow(account, row.hash(), row.approved()));
    }

    UserRow selectUser(@Param("loginId") String loginId);

    // 승인 대기 계정만 조회하고, 승인할 때는 바뀐 행의 개수를 돌려줌.
    List<Map<String, Object>> findPendingUsers();
    int approveUser(@Param("userId") long userId);

    // 장비 목록에 현재 상태와 로그인한 사람의 반납 가능 여부를 붙임.
    List<Map<String, Object>> findEquipment(@Param("admin") boolean admin, @Param("userId") long userId);
    void insertEquipment(@Param("assetNo") String assetNo, @Param("name") String name);

    // Service 트랜잭션이 끝날 때까지 장비 행을 잠금.
    default boolean lockEquipment(long equipmentId) {
        return selectEquipmentForUpdate(equipmentId) != null;
    }

    Long selectEquipmentForUpdate(@Param("equipmentId") long equipmentId);
    boolean isBusy(@Param("equipmentId") long equipmentId);

    // 대여·반납과 수리 시작·완료를 기록.
    void insertRental(@Param("equipmentId") long equipmentId, @Param("userId") long userId);
    int returnEquipment(@Param("equipmentId") long equipmentId, @Param("admin") boolean admin,
                        @Param("userId") long userId);
    void insertRepair(@Param("equipmentId") long equipmentId, @Param("note") String note);
    int finishRepair(@Param("equipmentId") long equipmentId);
}
