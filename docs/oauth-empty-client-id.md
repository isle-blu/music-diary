# OAuth Client ID 빈 값으로 인한 서버 기동 실패

## 증상

빌드는 성공하는데 `bootRun` 실행 시 애플리케이션이 시작되지 못했다.

```
Execution failed for task ':bootRun'.
> Process 'command '.../bin/java'' finished with non-zero exit value 1
```

Gradle 스택트레이스만으로는 원인을 알 수 없었다.

---

## 원인 찾기

Gradle 스택트레이스는 래퍼 레이어 로그가 대부분이라 진짜 원인이 묻힌다. 로그를 파일로 저장해 `Caused by`를 전부 뽑았다:

```bash
./gradlew bootRun > error.log 2>&1
grep -n "Caused by" error.log
```

여러 개가 나왔는데, **가장 마지막(줄 번호가 큰) 것이 근본 원인**이다:

```
899: Caused by: java.lang.IllegalStateException:
     Client id of registration 'google' must not be empty.
```

부수적으로 발견된 것:

```
113: Caused by: org.postgresql.util.PSQLException:
     ERROR: permission denied for schema public
```

→ 이건 PostgreSQL 스키마 권한 문제로, 별도 해결이 필요했다.

---

## 원인

`application.yml`에 Google OAuth2 설정 블록은 있는데, 아직 실제 Client ID/Secret을 발급받지 않아 빈 값이었다.

Spring Boot는 **`google` registration 블록이 존재하면 `client-id`와 `client-secret`이 비어있는지 검증**한다. 빈 문자열이면 기동을 중단시킨다.

```yaml
# 문제가 된 설정
client-id: ${GOOGLE_CLIENT_ID:}    # 환경변수 없으면 "" → 검증 실패
```

`SecurityConfig`에서 OAuth2 로그인을 실제로 쓰지 않더라도, **yml에 블록이 있다는 것만으로 검증이 동작**한다.

---

## 해결

환경변수의 기본값을 빈 문자열이 아닌 placeholder로 지정했다.

```yaml
# 수정 후
client-id: ${GOOGLE_CLIENT_ID:local-dummy-client-id}
client-secret: ${GOOGLE_CLIENT_SECRET:local-dummy-client-secret}
```

이러면 환경변수가 없어도 dummy 값이 들어가므로 검증을 통과한다. 실제 OAuth 로그인을 붙일 때 진짜 값으로 교체하면 된다.

---

## 함께 해결한 것: PostgreSQL 스키마 권한

```
ERROR: permission denied for schema public
```

`GRANT ALL PRIVILEGES ON DATABASE`만으로는 부족하다. PostgreSQL 15부터 `public` 스키마 권한이 분리되었기 때문에 별도 부여가 필요하다:

```bash
psql postgres
```

```sql
\c musicdiary
GRANT ALL ON SCHEMA public TO musicdiary_user;
```

---

## 교훈

1. **Gradle 에러는 `Caused by`의 마지막 줄을 봐라.** 위쪽은 전부 래퍼 레이어 로그다.

   ```bash
   ./gradlew bootRun > error.log 2>&1
   grep -n "Caused by" error.log
   ```

2. **Spring Boot의 설정 검증은 "사용 여부"가 아니라 "설정 존재 여부"로 동작한다.** 안 쓰는 설정이라도 블록이 있으면 검증된다.

3. **환경변수 기본값을 활용하라.** `${VAR:default}` 문법으로 로컬 개발 시 기동을 막지 않으면서, 실제 값은 환경변수로 주입할 수 있다.

4. **에러가 여러 개 겹쳐 있을 수 있다.** OAuth 문제를 고쳐도 PostgreSQL 권한 문제가 남아있었다. 로그 전체를 훑어보는 게 좋다.
