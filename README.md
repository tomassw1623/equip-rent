<img width="865" height="839" alt="{8E899A22-4484-4CB7-BB47-B104186C05F1}" src="https://github.com/user-attachments/assets/ac744a04-8a54-4007-9e52-89bfb91fa817" />


# 장비 대여

회원가입하고 관리자 승인을 받으면 장비를 빌리고 반납할 수 있습니다. 관리자는 장비 등록이랑 수리 시작·완료도 할 수 있습니다.

## 실행

[8085](http://127.0.0.1:8085)이고 관리자 아이디는 admin

## 코드랑 DB

리엑트 에서 버튼을 찾고 Controller → Service → Repository 순서로 봐요. DTO는 입력값, Security는 로그인과 권한, Repository 메서드가 실행하는 SQL은 mapper/EquipmentRepository.xml에서 봅니다.

DB는 사용자, 장비, 대여, 수리 4개예요. 대여 기록에는 누가 어떤 장비를 빌렸는지 번호로 연결했어요. 반납이나 수리 완료 때는 시간을 채워서 이력으로 남김.


<img width="403" height="419" alt="{214C98E6-F5D8-4CFA-84F6-6F49D2A015B0}" src="https://github.com/user-attachments/assets/b8e9b26c-eff0-4b46-a988-2a9a7a7a8f8d" />


## 확인한 것

8085에서 가입 → 승인 → 로그인 → 장비 등록 → 대여·반납 → 수리까지 확인했어요. 같은 자산번호 등록이랑 수리 중 대여도 막혔어요.

## 같이 볼 개발 블로그

- 화면 버튼과 서버 요청. [React 버튼 이벤트](https://andongmin.com/dev-note/docs/react/ch2/ch2-5/) · [달레의 fetch 예제](https://daleseo.com/js-window-fetch/)
- 요청을 받는 건 Controller랑 DTO에서. [Spring 요청 처리 흐름](https://velog.io/@uhae451/Spring-요청-처리-흐름)
- 비밀번호 비교는 Security에서 보고, SQL 실행은 Repository에서. [BCrypt 예제](https://velog.io/@rlawlxo1234/Bcrypt-해싱에-대해-알아보자) · [MyBatis Mapper XML](https://mybatis.org/mybatis-3/sqlmap-xml.html)
- 기본키·외래키는 schema.sql [PK와 FK](https://funnykyeon.github.io/db/post99/) · [PostgreSQL 트랜잭션과 락](https://velog.io/@jinwoo_study/PostgreSQL-29.-트랜잭션과-락)
