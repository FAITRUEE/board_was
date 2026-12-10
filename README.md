# 통합 협업 + AI 작성 도우미 게시판 플랫폼 - Backend API

Spring Boot + MySQL 기반 통합 협업 플랫폼 백엔드 API 서버입니다.
**게시판**, **칸반 보드**, **팀 공동 편집 방**, **AI 작성 도우미**를 RESTful API와 WebSocket으로 제공합니다.

---

## 🔗 바로가기

- [Frontend Repository](https://github.com/FAITRUEE/board_web)
- [Backend Repository](https://github.com/FAITRUEE/board_was)

---

## 🎯 핵심 기능

### 📝 게시판
- JWT 인증 (Spring Security + BCrypt)
- 게시글 CRUD (페이지네이션, 정렬, 검색, 카테고리/태그 필터)
- 파일 업로드 (로컬 저장, UUID 파일명)
- 비밀글 (BCrypt 암호화)
- 댓글 시스템
- 좋아요 (UNIQUE 제약으로 중복 방지)
- 조회수 자동 증가

### 🤝 공동 편집 방
- 팀 기반 편집 방 생성/조회/삭제
- WebSocket(STOMP) 실시간 동시 편집
  - `/app/collab-room/{roomId}/edit` → `/topic/collab-room/{roomId}`
- 현재 편집 중인 팀원 목록 실시간 표시 (JOIN/LEAVE 때 서버가 전체 목록 전송)
- 편집 세션 정리: 연결 끊김 감지(SessionDisconnectEvent), 5분 주기 비활성 세션 정리, 서버 재시작 시 초기화
- 내용 자동 저장 (PUT API)
- **버전 기록**: 5분 간격 자동 스냅샷 · 수동 저장 · 미리보기 · 복원(복원 전 상태도 자동 저장), 같은 내용은 중복 저장 안 함
- 편집 완료 시 게시글로 발행 (카테고리/태그 지정)
- 팀원만 접근 가능 (fetch join으로 N+1 없이 권한 검증)

### 📊 칸반 보드
- 팀별 보드 관리
- 카드 CRUD + 드래그 이동 (status/position 변경)
- 우선순위 (LOW/MEDIUM/HIGH/URGENT)
- 체크리스트 (추가/토글/삭제)
- 카드 댓글
- 담당자 지정, 마감일 관리
- 실시간 동기화: 카드·체크리스트·댓글 변경을 REST로 저장한 뒤 서버가 `/topic/kanban/{boardId}`로 이벤트 발행 → 다른 팀원 화면이 다시 불러옴

### 🤖 AI 작성 도우미
- Ollama API 연동 (로컬 LLM)
- 게시글 초안 생성 지원

---

## 🛠️ 기술 스택

| 분류 | 기술 |
|------|------|
| Language | Java 17 |
| Framework | Spring Boot 3.2.1 |
| Security | Spring Security, JWT (HS512), BCrypt |
| ORM | Spring Data JPA, Hibernate |
| DB | MySQL 8.0, Flyway 마이그레이션 (V1~V10) |
| 실시간 | WebSocket, STOMP, SockJS |
| Build | Gradle 8.x |
| AI | Ollama REST API |

---

## 🗄️ ERD (Entity Relationship Diagram)

- [ERD 문서 보기](./ERD.md)

```mermaid
erDiagram
    users {
        bigint id PK
        varchar email UK
        varchar username UK
        varchar password
        datetime created_at
        datetime updated_at
    }

    categories {
        bigint id PK
        varchar name UK
        varchar color
        varchar icon
        varchar description
        datetime created_at
    }

    tags {
        bigint id PK
        varchar name UK
        int use_count
        datetime created_at
    }

    posts {
        bigint id PK
        varchar title
        text content
        int views
        int like_count
        int comment_count
        boolean is_secret
        varchar secret_password
        boolean is_collaborative
        bigint author_id FK
        bigint team_id FK
        bigint category_id FK
        datetime created_at
        datetime updated_at
    }

    post_tags {
        bigint post_id FK
        bigint tag_id FK
    }

    comments {
        bigint id PK
        text content
        bigint post_id FK
        bigint author_id FK
        datetime created_at
        datetime updated_at
    }

    post_likes {
        bigint id PK
        bigint post_id FK
        bigint user_id FK
        datetime created_at
    }

    post_attachments {
        bigint id PK
        varchar original_file_name
        varchar stored_file_name
        varchar file_path
        bigint file_size
        varchar content_type
        boolean is_image
        bigint post_id FK
        datetime created_at
    }

    team {
        bigint id PK
        varchar name
        varchar description
        bigint created_by FK
        datetime created_at
        datetime updated_at
    }

    team_member {
        bigint id PK
        bigint team_id FK
        bigint user_id FK
        varchar role
        datetime joined_at
    }

    kanban_board {
        bigint id PK
        varchar name
        varchar description
        bigint team_id FK
        datetime created_at
        datetime updated_at
    }

    kanban_card {
        bigint id PK
        varchar title
        text description
        varchar status
        int position
        varchar priority
        datetime due_date
        bigint board_id FK
        bigint assigned_to FK
        bigint created_by FK
        datetime created_at
        datetime updated_at
    }

    kanban_checklist_item {
        bigint id PK
        varchar text
        boolean completed
        int position
        bigint card_id FK
        datetime created_at
    }

    kanban_card_comment {
        bigint id PK
        text content
        bigint card_id FK
        bigint user_id FK
        datetime created_at
    }

    collab_rooms {
        bigint id PK
        varchar title
        text content
        boolean is_published
        bigint published_post_id
        bigint team_id FK
        bigint created_by FK
        datetime created_at
        datetime updated_at
    }

    edit_session {
        bigint id PK
        varchar target_type "POST | COLLAB_ROOM"
        bigint target_id
        bigint user_id
        varchar session_id
        datetime connected_at
        datetime last_active
    }

    edit_history {
        bigint id PK
        bigint room_id FK
        bigint user_id FK
        varchar title
        text content_snapshot
        varchar change_description
        datetime created_at
    }

    %% ── 사용자 관계 ──
    users ||--o{ posts             : "작성"
    users ||--o{ comments          : "작성"
    users ||--o{ post_likes        : "좋아요"
    users ||--o{ team              : "팀 생성"
    users ||--o{ team_member       : "팀 소속"
    users ||--o{ kanban_card_comment : "댓글 작성"
    users ||--o{ collab_rooms      : "방 생성"
    users ||--o{ edit_history      : "버전 저장"

    %% ── 게시글 관계 ──
    categories ||--o{ posts        : "카테고리"
    team       ||--o{ posts        : "팀 게시글"
    posts      ||--o{ post_tags    : ""
    tags       ||--o{ post_tags    : ""
    posts      ||--o{ comments     : "댓글"
    posts      ||--o{ post_likes   : "좋아요"
    posts      ||--o{ post_attachments : "첨부파일"

    %% ── 팀 / 칸반 관계 ──
    team       ||--o{ team_member  : "구성원"
    team       ||--o{ kanban_board : "보드"
    team       ||--o{ collab_rooms : "편집 방"
    collab_rooms ||--o{ edit_history : "버전 기록"
    kanban_board ||--o{ kanban_card : "카드"
    users      ||--o{ kanban_card  : "담당자(assigned_to)"
    users      ||--o{ kanban_card  : "생성자(created_by)"
    kanban_card ||--o{ kanban_checklist_item : "체크리스트"
    kanban_card ||--o{ kanban_card_comment   : "댓글"
```

---

## 📁 프로젝트 구조

```
src/main/java/com/example/board/
├── config/
│   ├── SecurityConfig.java          # CORS, JWT 필터, 엔드포인트 권한
│   ├── WebConfig.java               # MVC 설정
│   ├── WebSocketConfig.java         # STOMP 브로커 설정
│   └── WebSocketEventListener.java  # 연결 끊김·주기 정리·재시작 시 편집 세션 정리
│
├── controller/
│   ├── AuthController.java
│   ├── PostController.java
│   ├── CommentController.java
│   ├── CategoryController.java
│   ├── TagController.java
│   ├── TeamController.java
│   ├── KanbanController.java
│   ├── CollabRoomController.java    # 공동 편집 방 REST
│   ├── CollaborativeEditController.java  # WebSocket 메시지 핸들러
│   └── AIController.java
│
├── service/
│   ├── AuthService.java
│   ├── PostService.java
│   ├── CommentService.java
│   ├── PostLikeService.java
│   ├── CategoryService.java
│   ├── TagService.java
│   ├── TeamService.java
│   ├── KanbanService.java
│   ├── CollabRoomService.java       # 공동 편집 방 비즈니스 로직
│   ├── CollaborativeEditService.java # WebSocket 세션 관리
│   ├── FileStorageService.java
│   └── AIService.java
│
├── repository/
│   ├── UserRepository.java
│   ├── PostRepository.java
│   ├── CommentRepository.java
│   ├── CategoryRepository.java
│   ├── TagRepository.java
│   ├── TeamRepository.java
│   ├── KanbanBoardRepository.java
│   ├── KanbanCardRepository.java
│   ├── KanbanCardCommentRepository.java
│   ├── CollabRoomRepository.java    # findActiveRoomsByUserId, findByIdWithTeamAndMembers
│   ├── EditSessionRepository.java   # 실시간 편집 접속자
│   ├── EditHistoryRepository.java   # 버전 기록
│   ├── PostLikeRepository.java
│   └── PostAttachmentRepository.java
│
├── entity/
│   ├── User.java
│   ├── Post.java
│   ├── Comment.java
│   ├── Category.java
│   ├── Tag.java
│   ├── PostAttachment.java
│   ├── PostLike.java
│   ├── Team.java
│   ├── TeamMember.java
│   ├── KanbanBoard.java
│   ├── KanbanCard.java
│   ├── KanbanCardComment.java
│   ├── ChecklistItem.java
│   ├── CollabRoom.java              # 공동 편집 방 엔티티
│   ├── EditSession.java             # 편집 접속자 (target_type: POST / COLLAB_ROOM)
│   └── EditHistory.java             # 공동 편집 방 버전 스냅샷
│
├── dto/
│   ├── request/
│   │   ├── CreatePostRequest.java
│   │   └── UpdatePostRequest.java
│   ├── response/
│   │   ├── PostResponse.java
│   │   └── PostListResponse.java
│   ├── collab/
│   │   ├── CollabRoomCreateRequest.java
│   │   ├── CollabRoomContentRequest.java
│   │   ├── CollabRoomPublishRequest.java
│   │   ├── CollabRoomResponse.java
│   │   └── EditHistoryResponse.java
│   └── websocket/
│       ├── CollaborativeEditMessage.java
│       └── KanbanBoardEventMessage.java  # 칸반 변경 이벤트
│
├── security/
│   ├── JwtTokenProvider.java
│   ├── JwtAuthenticationFilter.java
│   └── UserPrincipal.java
│
└── exception/
    └── GlobalExceptionHandler.java
```

---

## 📋 API 엔드포인트

### 인증
```
POST /api/auth/signup
POST /api/auth/login
```

### 게시글
```
GET    /api/posts                         # 목록 (page, size, sort, categoryId, tagName, keyword)
GET    /api/posts/{id}                    # 상세
POST   /api/posts                         # 작성 (multipart/form-data)
PUT    /api/posts/{id}                    # 수정
DELETE /api/posts/{id}                    # 삭제
POST   /api/posts/{id}/views              # 조회수 증가
POST   /api/posts/{id}/like               # 좋아요 토글
POST   /api/posts/{id}/verify-password    # 비밀글 확인
GET    /api/posts/attachments/{filename}  # 첨부파일 다운로드
```

### 공동 편집 방 (인증 필요)
```
GET    /api/collab-rooms                  # 내 활성 방 목록
POST   /api/collab-rooms                  # 방 생성 { teamId, title }
GET    /api/collab-rooms/{roomId}         # 방 상세
PUT    /api/collab-rooms/{roomId}/content # 내용 저장 { title, content }
POST   /api/collab-rooms/{roomId}/publish # 게시글 발행 { categoryId, tags }
DELETE /api/collab-rooms/{roomId}         # 방 삭제
GET    /api/collab-rooms/{roomId}/history                     # 버전 기록 (최근 50개)
POST   /api/collab-rooms/{roomId}/history                     # 현재 버전 저장 { description }
POST   /api/collab-rooms/{roomId}/history/{historyId}/restore # 버전 복원
```

### WebSocket (STOMP)
```
연결: /ws (SockJS)

# 공동 편집 방 (JOIN / LEAVE / CONTENT_CHANGE, JOIN·LEAVE 응답에 현재 편집자 목록 포함)
발행: /app/collab-room/{roomId}/edit
구독: /topic/collab-room/{roomId}

# 게시글 편집 (레거시)
발행: /app/post/{postId}/edit
구독: /topic/post/{postId}

# 칸반 보드 이벤트 (서버 발행 전용 — 변경은 REST API로)
구독: /topic/kanban/{boardId}
이벤트: CARD_CREATED · CARD_UPDATED · CARD_MOVED · CARD_DELETED · CHECKLIST_CHANGED · COMMENT_CHANGED
```

### 카테고리
```
GET    /api/categories
POST   /api/categories
PUT    /api/categories/{id}
DELETE /api/categories/{id}
```

### 태그
```
GET /api/tags
GET /api/tags/popular
```

### 댓글
```
GET    /api/posts/{postId}/comments
POST   /api/posts/{postId}/comments
PUT    /api/posts/{postId}/comments/{id}
DELETE /api/posts/{postId}/comments/{id}
```

### 팀
```
GET    /api/teams/my
POST   /api/teams
GET    /api/teams/{id}
GET    /api/teams/{id}/members
POST   /api/teams/{id}/members            # 팀원 초대 { email, role } (OWNER/ADMIN)
DELETE /api/teams/{id}/members/{memberId} # 팀원 제거 (OWNER/ADMIN)
DELETE /api/teams/{id}                    # 팀 삭제 (OWNER)
```

### 칸반
```
GET    /api/kanban/boards/my
GET    /api/kanban/teams/{teamId}/boards
POST   /api/kanban/boards
GET    /api/kanban/boards/{boardId}
DELETE /api/kanban/boards/{boardId}
POST   /api/kanban/boards/{boardId}/cards
PUT    /api/kanban/boards/{boardId}/cards/{cardId}
DELETE /api/kanban/boards/{boardId}/cards/{cardId}
PATCH  /api/kanban/boards/{boardId}/cards/{cardId}/move
POST   /api/kanban/boards/{boardId}/cards/{cardId}/checklist
PATCH  /api/kanban/boards/{boardId}/cards/{cardId}/checklist/{itemId}/toggle
DELETE /api/kanban/boards/{boardId}/cards/{cardId}/checklist/{itemId}
GET    /api/kanban/boards/{boardId}/cards/{cardId}/comments
POST   /api/kanban/boards/{boardId}/cards/{cardId}/comments
DELETE /api/kanban/boards/{boardId}/cards/{cardId}/comments/{commentId}
```

---

## 🗄️ DB 마이그레이션 (Flyway)

| 버전 | 내용 |
|------|------|
| V1 | user |
| V2 | post |
| V3 | comment |
| V4 | tag, post_tag |
| V5 | 첨부파일 |
| V6 | team, team_member |
| V7 | kanban (보드·카드·체크리스트·카드 댓글) |
| V8 | 실시간 편집 (edit_session, edit_history 초기안) |
| V9 | collab_rooms |
| V10 | edit_session · edit_history 재설계 (target_type 기반 세션, 방 기준 버전 기록) |

> 참고: 엔티티 테이블(`users`, `posts` 등)은 현재 JPA `ddl-auto: update`로 생성되며, V1·V2 마이그레이션의 테이블명과 다릅니다(정리 예정).

---

## 🚀 시작하기

### 필수 요구사항
- JDK 17 이상
- MySQL 8.0 이상

### DB 초기 설정

```sql
CREATE DATABASE boarddb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'boarduser'@'localhost' IDENTIFIED BY 'your_password';
GRANT ALL PRIVILEGES ON boarddb.* TO 'boarduser'@'localhost';
FLUSH PRIVILEGES;
```

### 비밀값 넣기

DB 비밀번호와 JWT 키는 저장소에 넣지 않습니다. 환경 변수로 주거나, 프로젝트 폴더에 `secrets.properties`를 만들어 넣으면 됩니다(`.gitignore`에 포함).

```properties
# secrets.properties (커밋하지 않음)
spring.datasource.password=your_password
jwt.secret=256bit 이상 임의 문자열
```

### 환경 변수

`application.properties`·`application.yml`은 아래 환경 변수를 참조합니다:

| 변수 | 설명 | 기본값 |
|------|------|--------|
| `DB_USERNAME` | DB 계정 | `boarduser` |
| `DB_PASSWORD` | DB 비밀번호 | (필수) |
| `JWT_SECRET` | JWT 서명 키 (256bit+) | (필수) |
| `FILE_UPLOAD_DIR` | 파일 저장 경로 | `./uploads` |
| `OLLAMA_API_URL` | Ollama API 주소 | `http://localhost:11434` |
| `OLLAMA_MODEL` | 사용할 모델 | `exaone3.5:7.8b` |

### 실행

```bash
./gradlew bootRun                                         # 기본 실행
./gradlew bootRun --args='--spring.profiles.active=dev'  # 개발 프로파일
./gradlew build                                           # 빌드
./gradlew test                                            # 테스트
```

- API 서버: `http://localhost:8080`

---

## 🔐 보안 설정

**공개 (인증 불필요)**
- `GET /api/posts`, `GET /api/posts/**`
- `GET /api/categories/**`, `GET /api/tags/**`
- `POST /api/auth/**`
- `GET /api/posts/attachments/**`
- `OPTIONS /**` (CORS preflight)
- `/ws/**` (WebSocket)

**인증 필요**
- 게시글 작성/수정/삭제, 좋아요
- 댓글 작성/수정/삭제
- `/api/teams/**`, `/api/collab-rooms/**`, `/api/kanban/**`
- 칸반 체크리스트·댓글은 그 카드에 속한 항목인지 확인한 뒤 수정·삭제합니다 (다른 보드의 항목 id로 조작하지 못하게)
- 오류 응답에 스택 트레이스를 넣지 않습니다 (`include-stacktrace=never`)

---

## 👨‍💻 개발자
- **이름**: 이성진
- **기간**: 2026.01 ~ 2026.09 (2026.05 공동 편집 방, 2026.09 실시간 세션 정리·버전 기록·칸반 실시간 동기화)
- **역할**: Full-Stack Developer

---

## 📄 라이선스
MIT License
