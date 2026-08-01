# 홈 디렉토리에 잘못 생성된 Git 저장소

## 증상

Claude Code가 응답 없이 10분 이상 멈추고, 중단 버튼도 동작하지 않았다. 게다가 작업 내용이 요청과 무관한 방향으로 흘러가는 것처럼 보였다.

원인을 찾기 위해 `git status`를 실행했더니, **수천 개의 파일이 `deleted:` 상태로 표시**되었다:

```
deleted: ../../../../../../../../../blog/blu-wiki/README.md
deleted: ../../../../../../../../../blog/blu-wiki/example/content/...
deleted: ../../../../../../../../../blu-wiki/theme/src/components/...
...
```

전부 현재 프로젝트와 무관한, 전혀 다른 프로젝트의 파일들이었다. Untracked 목록에는 `Desktop/`, `Documents/`, `Library/` 같은 홈 디렉토리 폴더까지 나왔다.

---

## 원인

```bash
git rev-parse --show-toplevel
# /Users/dingding
```

**홈 디렉토리 자체가 Git 저장소의 루트였다.**

```bash
ls -la ~/.git
# drwxr-xr-x  14 dingding  staff  448  6월 28 10:24 .
# -rw-r--r--   1 dingding  staff   13  8월 28 2023 COMMIT_EDITMSG
# -rw-r--r--   1 dingding  staff  309  8월 28 2023 config
# ...
```

날짜를 보면 **2022~2023년에 실수로 `git init`을 실행**한 흔적이었다. 그 이후 홈 디렉토리 아래 모든 폴더(`blog/`, `blu-wiki/`, `code/` 등)가 이 거대한 저장소에 추적되고 있었다.

`playlist_project`에는 자체 `.git`이 없었기 때문에, Git이 상위 디렉토리를 거슬러 올라가다 `~/.git`을 만나 그걸 저장소로 인식한 것이다.

### 왜 Claude Code가 멈췄나

Claude Code는 작업 시 Git 상태를 참조하는데, **수천 개 파일의 변경 사항을 스캔하느라 응답 불가 상태**에 빠진 것으로 보인다.

---

## 해결

### 1. 상황 파악

먼저 실제 파일이 삭제된 게 아님을 확인했다. `deleted:` 표시는 "Git이 추적하던 파일이 현재 작업 디렉토리에서 안 보인다"는 의미일 뿐, 디스크의 파일은 멀쩡했다.

> **주의**: 이 상태에서 `git add`, `git commit`, `git checkout -- .`, `git clean` 등을 실행하면 **실제로 파일이 삭제될 수 있다.** 절대 실행하면 안 된다.

### 2. 홈 디렉토리의 .git 제거

```bash
rm -rf ~/.git
```

`.git`은 Git의 메타데이터(커밋 기록, 인덱스)일 뿐이므로, 이걸 지워도 실제 파일은 그대로 남는다.

### 3. 프로젝트 전용 저장소 초기화

```bash
cd ~/code/playlist_project
git init
git add .
git commit -m "Initial commit"
```

확인:

```bash
git status
# On branch main
# nothing to commit, working tree clean
```

이후 Claude Code도 정상 동작했다.

---

## 교훈

1. **`git init`은 실행 위치를 반드시 확인하고 하라.** 특히 홈 디렉토리나 `/` 같은 상위 경로에서는 절대 실행하면 안 된다.

2. **`git status` 결과가 이상하면 `git rev-parse --show-toplevel`부터 확인하라.** 저장소 루트가 예상과 다르면 이런 문제다.

3. **AI 코딩 도구가 멈추면 환경을 의심하라.** 도구 자체의 버그보다 환경 문제일 가능성이 있다. 특히 Git, 빌드 캐시, 백그라운드 프로세스 등.

4. **`.git` 삭제는 파일 삭제가 아니다.** 버전 관리 기록만 사라지고 실제 콘텐츠는 남는다. (단, 커밋만 되어 있고 작업 디렉토리에 없는 파일은 복구 불가하므로 사전 확인 필요)

---

## 관련 명령어

```bash
# 현재 Git 저장소 루트 확인
git rev-parse --show-toplevel

# 상위 디렉토리의 저장소를 자동으로 열지 않도록 설정 (VS Code)
"git.openRepositoryInParentFolders": "never"
```
