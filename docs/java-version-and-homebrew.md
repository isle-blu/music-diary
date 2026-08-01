# Java 버전 충돌과 Homebrew 이중 설치

## 증상

Spring Boot 실행 시 빌드 실패:

```
Could not resolve org.springframework.boot:spring-boot-gradle-plugin:3.5.0.
> Dependency requires at least JVM runtime version 17. This build uses a Java 11 JVM.
```

Spring Boot 3.x는 Java 17 이상을 요구하는데, 시스템이 Java 11을 사용하고 있었다.

---

## 원인 추적 과정

### 1단계: 설치된 Java 확인

```bash
/usr/libexec/java_home -V
# The operation couldn't be completed. Unable to locate a Java Runtime.
```

그런데 정작 `java -version`은 정상 동작하며 `openjdk 11.0.24`를 출력했다.

**원인**: Homebrew로 설치한 JDK는 시스템 표준 경로(`/Library/Java/JavaVirtualMachines/`)에 심볼릭 링크가 자동으로 걸리지 않는다. 그래서 `java_home`은 못 찾지만 PATH에 있는 `java` 명령어는 동작한 것.

### 2단계: Java 17 설치 시도

```bash
brew install openjdk@17
sudo ln -sfn /opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk \
  /Library/Java/JavaVirtualMachines/openjdk-17.jdk
```

심볼릭 링크는 생성됐지만 여전히 `java_home`이 못 찾았다. 확인해보니 링크가 가리키는 경로 자체가 존재하지 않았다:

```bash
ls -la /opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk
# No such file or directory
```

### 3단계: 진짜 원인 발견 — Homebrew가 두 개

`brew install`의 출력을 자세히 보니:

```
/usr/local/Cellar/openjdk@17/17.0.19: 636 files, 319.3MB
```

`/opt/homebrew`가 아니라 **`/usr/local`**에 설치되고 있었다. 확인 결과:

```bash
arch                        # arm64 (Apple Silicon)
file /opt/homebrew/bin/brew # 존재
file /usr/local/bin/brew    # 존재  ← 둘 다 있음
```

**Apple Silicon Mac인데 Homebrew가 두 군데 설치되어 있었다.**

| 경로 | 용도 | 설치된 Java |
|---|---|---|
| `/opt/homebrew` | Apple Silicon 네이티브 | openjdk@11 |
| `/usr/local` | Intel/Rosetta 레거시 | openjdk@17 |

즉, `brew install openjdk@17`이 레거시 Homebrew로 실행되면서 엉뚱한 곳에 설치됐고, 정작 PATH에서 우선권을 가진 건 `/opt/homebrew`의 Java 11이었다.

### 4단계: PATH 우선순위 문제

```bash
which -a java
# /opt/homebrew/opt/openjdk@11/bin/java   ← 얘가 먼저 잡힘
# /opt/homebrew/opt/openjdk@11/bin/java
# /opt/homebrew/opt/openjdk@11/bin/java
# /usr/bin/java
```

`~/.zshrc`에 `openjdk@11` PATH가 등록되어 있었고, `JAVA_HOME`을 17로 바꿔도 **PATH가 우선하기 때문에** `java` 명령어는 계속 11을 실행했다.

> **핵심**: `JAVA_HOME`을 바꿔도 PATH에 다른 버전의 `bin` 경로가 앞에 있으면 그게 실행된다.

---

## 해결

### 즉시 해결 (PATH 우선순위 조정)

`/opt/homebrew`에 Java 17을 설치하고 링크 전환:

```bash
/opt/homebrew/bin/brew install openjdk@17
/opt/homebrew/bin/brew unlink openjdk@11
/opt/homebrew/bin/brew link openjdk@17 --force
```

`~/.zshrc`의 PATH 설정을 17로 변경:

```bash
export PATH="/opt/homebrew/opt/openjdk@17/bin:$PATH"
```

확인:

```bash
java -version
# openjdk version "17.0.19"
```

### 근본 해결 (환경 정리)

이후 별도 작업으로 환경 전체를 정리했다:

- `/usr/local`의 레거시 Homebrew 완전 제거
- `openjdk@11` 삭제, `openjdk@17`만 유지
- `~/.zshrc`의 중복 PATH 설정 정리

---

## IDE 설정도 따로 맞춰야 한다

터미널에서 `java -version`이 17로 나와도, **VS Code의 Java Language Server는 자체 설정을 따로 갖는다.**

`~/Library/Application Support/Code/User/settings.json`:

```json
"java.configuration.runtimes": [
  {
    "name": "JavaSE-17",
    "path": "/opt/homebrew/opt/openjdk@17",
    "default": true
  }
]
```

설정을 고쳐도 에러가 남아있다면 언어 서버 캐시가 원인이다:

```
Cmd+Shift+P → Java: Clean Java Language Server Workspace
```

---

## 교훈

1. **`which -a`로 PATH 전체를 확인하라.** 같은 경로가 여러 번 나오면 `.zshrc`에 중복 등록된 것이다.
2. **Homebrew는 아키텍처별로 설치 경로가 다르다.** Apple Silicon은 `/opt/homebrew`, Intel/Rosetta는 `/usr/local`. 둘 다 있으면 어느 쪽 `brew`가 실행되는지 확인해야 한다.
3. **`JAVA_HOME`과 PATH는 별개다.** 둘 다 맞춰야 한다.
4. **IDE는 시스템 환경과 별개의 설정을 갖는다.** 터미널이 정상이어도 IDE가 에러를 낼 수 있다.
