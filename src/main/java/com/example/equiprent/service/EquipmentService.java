package com.example.equiprent.service;

import java.util.List;
import java.util.Map;
import com.example.equiprent.dto.EquipmentDto.Account;
import com.example.equiprent.repository.EquipmentRepository;
import com.example.equiprent.repository.EquipmentRepository.LoginRow;
import com.example.equiprent.security.EquipmentSecurity;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// 가입 승인이나 장비 대여가 가능한지 판단하고, 저장과 조회는 Repository에 맡긴다.
// 블로그에서 트랜잭션이 끝날 때 행 잠금이 풀리는 부분을 보고, 내 코드는 rent()가 장비를 잠그고 확인한 뒤 저장하는 순서로 보면 돼요. https://velog.io/@jinwoo_study/PostgreSQL-29.-트랜잭션과-락
@Service
public class EquipmentService {
    private final EquipmentRepository repository;
    private final EquipmentSecurity security;

    // DB 작업에 쓸 Repository와 비밀번호 확인에 쓸 Security를 받아 둔다.
    public EquipmentService(EquipmentRepository repository, EquipmentSecurity security) {
        this.repository = repository;
        this.security = security;
    }

    // 설정에 최초 관리자 비밀번호가 있으면 해시로 바꿔 저장을 요청한다. 기존 admin은 Repository에서 유지한다.
    public void createFirstAdmin(String password) {
        if (password != null && !password.isBlank()) {
            repository.insertFirstAdmin(security.hashPassword(password));
        }
    }

    // admin 아이디는 가입에 쓸 수 없게 하고, 비밀번호를 해시로 저장한다. 중복 아이디면 409를 돌려준다.
    public void signup(String loginId, String password) {
        if (loginId.equals("admin")) {
            throw conflict("사용할 수 없는 아이디예요.");
        }
        try {
            repository.insertUser(loginId, security.hashPassword(password));
        } catch (DuplicateKeyException error) {
            throw conflict("이미 사용 중인 아이디예요.");
        }
    }

    // 아이디로 계정을 찾고 비밀번호와 승인 여부를 확인한 뒤 로그인에 쓸 계정 정보를 돌려준다.
    public Account login(String loginId, String password) {
        LoginRow user = repository.findUser(loginId).orElse(null);
        if (user == null || !security.matchesPassword(password, user.hash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "아이디와 비밀번호를 확인해주세요.");
        }
        if (!user.approved()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "관리자 승인을 기다려주세요.");
        }
        return user.account();
    }

    // Repository에서 가입 승인 대기 중인 사용자만 읽어 온다.
    public List<Map<String, Object>> pendingUsers() {
        return repository.findPendingUsers();
    }

    // 사용자 ID로 가입을 승인한다. 승인 대기 상태에서 바뀐 행이 없으면 409를 돌려준다.
    public void approve(long userId) {
        if (repository.approveUser(userId) == 0) {
            throw conflict("승인 대기 중인 계정이 없어요.");
        }
    }

    // 사용자 ID와 관리자 여부를 넘겨 장비 목록과 반납 가능 여부를 조회한다.
    public List<Map<String, Object>> list(Account account) {
        return repository.findEquipment(account.admin(), account.id());
    }

    // 자산번호와 장비명을 저장한다. 이미 있는 자산번호면 409를 돌려준다.
    public void register(String assetNo, String name) {
        try {
            repository.insertEquipment(assetNo, name);
        } catch (DuplicateKeyException error) {
            throw conflict("이미 등록된 자산번호예요.");
        }
    }

    // 장비를 잠그고 대여나 수리 중인지 확인한 뒤, 한 트랜잭션에서 대여 기록을 저장한다.
    @Transactional
    public void rent(long equipmentId, long userId) {
        lockEquipment(equipmentId);
        checkAvailable(equipmentId);
        repository.insertRental(equipmentId, userId);
    }

    // 장비를 잠근 뒤 대여한 본인이나 관리자가 반납 시각을 기록한다.
    @Transactional
    public void giveBack(long equipmentId, Account account) {
        lockEquipment(equipmentId);
        int changed = repository.returnEquipment(equipmentId, account.admin(), account.id());
        if (changed == 0) {
            throw conflict("반납할 수 있는 대여가 없어요.");
        }
    }

    // 장비를 잠그고 대여나 수리 중이 아닌 경우에 수리 기록을 저장한다.
    @Transactional
    public void repair(long equipmentId, String note) {
        lockEquipment(equipmentId);
        checkAvailable(equipmentId);
        repository.insertRepair(equipmentId, note);
    }

    // 장비를 잠근 뒤 진행 중인 수리에 종료 시각을 기록한다. 진행 중인 수리가 없으면 409를 돌려준다.
    @Transactional
    public void finishRepair(long equipmentId) {
        lockEquipment(equipmentId);
        if (repository.finishRepair(equipmentId) == 0) {
            throw conflict("진행 중인 수리가 없어요.");
        }
    }

    // 같은 장비의 요청을 한 번에 하나씩 처리하고, 없으면 404를 돌려준다.
    private void lockEquipment(long equipmentId) {
        if (!repository.lockEquipment(equipmentId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "장비를 찾을 수 없어요.");
        }
    }

    // 진행 중인 대여나 수리가 있으면 409 오류로 다음 작업을 막는다.
    private void checkAvailable(long equipmentId) {
        if (repository.isBusy(equipmentId)) {
            throw conflict("대여 또는 수리 중인 장비예요.");
        }
    }

    // 중복이나 현재 상태 때문에 처리할 수 없을 때 사용할 409 오류를 만든다.
    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
