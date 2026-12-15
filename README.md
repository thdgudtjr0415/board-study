# board-study

스터디 Q&A 게시판을 목표로 만든 API와 Vue 화면. 댓글·알림(SSE)·이미지 업로드, JWT 인증, Docker 실행, 백업·복구 연습.
질문이 카카오톡에 묻히는 문제를 풀려는 목표에서 시작했고, 질문과 답변을 구분하는 기능은 아직 만들지 않았습니다.

## 기술

| 구분 | 사용한 것 |
|---|---|
| 백엔드 | Java 17, Spring Boot 4.0.8, Spring Security, JWT |
| 데이터 | MariaDB 11.8, MyBatis(읽기), Spring Data JPA(쓰기) |
| 화면 | Vue 3, Vite |
| 실행 환경 | Docker, Docker Compose (백엔드 + DB) |

## 구현한 기능

| 기능 | 내용 | 화면 |
|---|---|---|
| 회원 가입, 로그인 | 비밀번호는 BCrypt 해시로 저장, 로그인하면 JWT 발급(1시간) | 로그인만 |
| 게시글 | 작성, 목록(페이지 나누기), 조회, 수정, 삭제. 수정과 삭제는 작성자만 | 있음 |
| 조회수 | 작성자 본인의 조회는 세지 않음 | |
| 이미지 업로드 | jpg, png, 5MB까지. 저장 이름은 UUID로 바꿈 | 있음 |
| 댓글 | 작성, 조회, 수정, 삭제. 수정과 삭제는 작성자만 | API만 |
| 알림 | 내 글에 다른 사람이 댓글을 달면 생성, SSE로 실시간 전달, 읽음 처리 | API만 |
| 장소 검색 | 카카오 API를 호출해 필요한 값만 돌려줌 | API만 |

## API

"로그인"이 필요한 요청은 `Authorization: Bearer <토큰>` 헤더를 보냅니다.

| 요청 | 기능 | 로그인 |
|---|---|---|
| `POST /members` | 회원 가입 | |
| `POST /auth/login` | 로그인 | |
| `GET /posts?page=&size=` | 글 목록 | |
| `GET /posts/{id}` | 글 조회 | |
| `POST /posts` | 글 작성 | 필요 |
| `PUT /posts/{id}`, `DELETE /posts/{id}` | 글 수정, 삭제 | 필요 |
| `POST /images` | 이미지 업로드 | 필요 |
| `GET /images/{fileName}` | 이미지 보기 | |
| `GET /posts/{postId}/comments` | 댓글 목록 | |
| `POST /posts/{postId}/comments` | 댓글 작성 | 필요 |
| `PUT /comments/{id}`, `DELETE /comments/{id}` | 댓글 수정, 삭제 | 필요 |
| `GET /notifications`, `GET /notifications/unread-count` | 알림 목록, 안 읽은 개수 | 필요 |
| `PUT /notifications/{id}/read` | 알림 읽음 처리 | 필요 |
| `GET /notifications/stream` | 실시간 알림 (SSE) | 필요 |
| `GET /places?query=` | 장소 검색 | 필요 |

## 구조

```
Vue (5173)  ->  Controller  ->  Service  ->  MyBatis Mapper (읽기)  ->  MariaDB
                (HTTP)          (업무 규칙)    JPA Repository (쓰기)
```

| 폴더 | 내용 |
|---|---|
| `backend/` | API 서버. 기능별 패키지(`auth`, `member`, `post`, `comment`, `notification`, `image`, `place`) |
| `db/schema.sql` | 테이블 정의 (`member`, `post`, `comment`, `notification`) |
| `db/experiments.sql` | 인덱스, 페이지네이션 실험 기록 |
| `frontend/` | Vue 화면 |
| `compose.yaml` | 백엔드와 DB를 함께 실행하는 설정 |

## 고민한 것

- **인증과 권한 구분**: 토큰이 없으면 Security 단계에서 401, 토큰은 있지만 남의 글이면 Service에서 403으로 응답합니다.
- **조회수 동시성**: `view_count = view_count + 1`을 DB에서 한 번에 처리합니다. 100개 스레드가 동시에 조회해도 100이 늘어나는지 테스트합니다.
- **업로드 검증**: 확장자와 Content-Type을 확인하고, 이미지를 읽을 때는 서버가 만든 이름 형식만 허용해 경로 조작(`../`)을 막습니다.
- **알림 실패 분리**: 알림 저장에 실패해도 댓글 작성은 성공하도록 예외를 잡아 로그로 남깁니다.
- **페이지네이션 실험**: 글 10만 개로 측정하니 마지막 페이지에서 OFFSET 방식은 0.171초, 키셋 방식은 0.001초였습니다. 현재 앱은 페이지 번호 이동을 위해 OFFSET 방식을 씁니다.
- **실행 순서**: DB가 준비되기 전에 백엔드가 켜져 종료되는 문제를 겪고, `healthcheck`와 `depends_on`으로 해결했습니다.

## 운영 연습

내 PC의 Docker 환경에서 장애 상황을 직접 만들고 복구했습니다.

| 상황 | 확인한 것 | 대응 |
|---|---|---|
| DB를 끔 | 글 목록이 500, 로그에 `UnknownHostException: db` | `docker compose start db`. 백엔드는 다시 켜지 않아도 정상 |
| 백엔드 프로세스 종료 | `restart: unless-stopped`로 자동 재시작 | 설정으로 해결 |
| 컨테이너를 지우고 다시 만듦 | `db-data` volume에 저장한 글이 남음 | 설정으로 해결 |
| 글 삭제 | 목록이 빈 것 | `mariadb-dump`로 떠 둔 파일로 복구 |

백업과 복구 (Git Bash, `board-study` 폴더에서 실행). 백업 파일에는 회원 정보가 있어 저장소 바깥에 둡니다.

```bash
# 백업
docker compose exec -T db sh -c 'mariadb-dump --default-character-set=utf8mb4 -uboard_user -p"$MARIADB_PASSWORD" board_study' > ../backup.sql
# 복구
docker compose exec -T db sh -c 'mariadb --default-character-set=utf8mb4 -uboard_user -p"$MARIADB_PASSWORD" board_study' < ../backup.sql
```

## 실행 (Docker)

Java 17, Docker가 필요합니다.

1. `backend/pwd.env` 파일을 만들고 값을 채웁니다. 이 파일은 git에 올리지 않습니다.

```properties
DB_PASSWORD=
MARIADB_PASSWORD=        # DB_PASSWORD와 같은 값
MARIADB_ROOT_PASSWORD=
JWT_SECRET=              # Base64로 인코딩한 32바이트 이상의 값
KAKAO_REST_KEY=          # 카카오 REST API 키
```

2. jar를 만들고 컨테이너를 켭니다.

```bash
cd backend
./gradlew bootJar
cd ..
docker compose up -d --build
```

3. `http://localhost:8080/posts`를 열어 확인합니다. 처음에는 글이 없는 빈 DB입니다.

DB의 글은 `db-data` volume에 남습니다(`docker compose down -v`는 volume까지 지웁니다). 업로드한 이미지는 백엔드 컨테이너를 다시 만들면 사라집니다.

## 화면 실행

Node.js 22.18 이상 또는 24.12 이상이 필요합니다. 백엔드를 켠 상태에서 실행합니다.

```bash
cd frontend
npm install
npm run dev
```

`http://localhost:5173`을 엽니다.

화면의 CSS와 배치는 AI(Claude)의 도움을 받아 작성했습니다.

## 테스트

로컬 MariaDB(`localhost:3306`의 `board_study`)와 `backend/pwd.env`가 필요합니다. 일부 테스트는 글이 1개 이상 있어야 합니다.

```bash
cd backend
./gradlew test
```

JWT 발급과 검증, 비밀번호 해시, 401/403 응답, 글 수정 권한, 조회수 동시성을 확인합니다.

## 앞으로

- 댓글과 알림 화면
- 검색
- 업로드 이미지 보관 설정

## 배운 것

- **저장 방식은 바뀔 수 있다**: 처음에는 메모리(ArrayList)에 저장했고, Repository 인터페이스로 나눠 둔 뒤 DB로 바꿨습니다.
- **인증과 권한은 다르다**: 누구인지 모르면 401, 누구인지 알지만 남의 글이면 403입니다.
- **느린 이유는 측정해서 본다**: `EXPLAIN`, `ANALYZE`로 DB가 몇 줄을 읽는지 확인했습니다.
- **컨테이너 안의 `localhost`는 자기 자신이다**: DB에는 Compose의 서비스 이름으로 접속합니다.
- **켜진 것과 준비된 것은 다르다**: DB가 준비된 뒤에 백엔드가 켜지도록 설정해야 했습니다.
- **볼륨과 백업은 다르다**: 볼륨은 원본이 있는 곳이고, 백업은 따로 떠 둔 복사본입니다.

## 느낀 점

- **JWT**: `Authorization: Bearer 토큰` 헤더로 토큰을 받고, 거기서 `memberId`를 꺼내는 과정이 어려웠습니다.
- **예외 처리**: 예외를 조금 알게 됐습니다. `GlobalExceptionHandler`로 모아서 관리하고, 401은 EntryPoint에서 처리했습니다.
- **테스트**: 기존 테스트 방식과 MockMvc를 써 보며 테스트가 중요하다고 느꼈습니다.
- **Docker Compose**: 아직 다 이해하지는 못했지만, 컨테이너를 연결하는 것과 볼륨, 백업이 중요하다고 느꼈습니다.
- **다음에 키울 것**: 장애와 오류의 원인을 찾는 일은 아직 서툽니다.
