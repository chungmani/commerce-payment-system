# Commerce Payment System Git 컨벤션

작성일: 2026-11-26  
문서 버전: 1.0  
저장소 반영 위치: docs/GIT_CONVENTION.md

## 1. 목적과 적용 범위

이 문서는 commerce-payment-system의 브랜치, 커밋, Pull Request, 병합과 변경 이력 관리 기준이다. 혼자 개발하더라도 작업 목적과 검증 결과를 나중에 이해할 수 있게 기록한다.

- 기본 흐름은 작업 브랜치 → develop → main이다.
- main은 검증된 기준 버전, develop은 기능 통합, 작업 브랜치는 하나의 기능·수정·문서 작업에 사용한다.
- 2026-11-26 확인한 로컬 브랜치 이름은 main이다. 원격 서버의 최신 상태·기본 브랜치·보호 규칙과 develop 준비 여부는 이번 문서 작성으로 확인하거나 설정하지 않았다.
- 이 문서를 저장하는 것과 실제 브랜치 생성·GitHub 설정·커밋·push는 별도 작업이다. 초기 문서 정리 이후 기능 개발부터 아래 흐름을 적용한다.
- 브랜치 전략과 메시지 형식은 이 프로젝트의 선택이다. Git이나 GitHub가 특정 컨벤션을 강제한다는 의미는 아니다.

## 2. 브랜치 역할과 생성 기준

| 브랜치 | 역할 | 생성 기준 | PR 대상 |
|---|---|---|---|
| main | 검증된 기준 버전·배포 후보 | 장기 유지 | develop 또는 hotfix의 변경을 받음 |
| develop | 다음 기준 버전의 기능 통합 | 도입 시 검증된 main 기준으로 준비 | main |
| feature/... | 새 기능 | 최신 develop | develop |
| fix/... | 개발 중 발견한 버그 수정 | 최신 develop | develop |
| refactor/... | 동작을 유지하는 구조 개선 | 최신 develop | develop |
| test/... | 독립적인 테스트 보완 | 최신 develop | develop |
| docs/... | 문서 변경 | 최신 develop | develop |
| chore/... | 빌드·의존성·환경·작업 설정 | 최신 develop | develop |
| hotfix/... | main에 반영된 긴급 결함 수정 | 최신 main | main; 이후 main → develop 동기화 |

- 기능 개발은 main·develop에서 직접 진행하지 않는다.
- 하나의 작업 브랜치에는 관련된 한 가지 목적만 담는다. 회원가입과 결제·환불을 한 브랜치에서 함께 진행하지 않는다.
- 기능에 필요한 DTO·검증·테스트·관련 명세 수정은 같은 목적에 포함할 수 있다.
- develop이 아직 없다면 먼저 도입·원격 추적 준비를 끝낸 뒤 작업 브랜치를 만든다. 아래 예시 명령은 develop이 이미 준비되어 있다는 전제다.
- 현재 브랜치와 작업 중 변경을 확인하지 않고 다른 브랜치로 전환하거나 브랜치 이름을 바꾸지 않는다.
- 새 패키지·설정·Entity만 작성했더라도 새 기능을 구성하는 변경이면 feature 브랜치를 사용할 수 있다.

## 3. 브랜치 이름

형식: 유형/작업번호-영문설명

| 작업 | 예시 |
|---|---|
| 회원가입 | feature/01-member-signup |
| JWT 로그인 | feature/02-auth-login |
| 상품 조회 | feature/03-product-query |
| 환불 수량 오류 수정 | fix/12-refund-quantity |
| 결제 확정 구조 개선 | refactor/15-payment-confirmation |
| 원장 통합 테스트 | test/18-point-ledger |
| API 문서 수정 | docs/20-api-spec |
| 로컬 MySQL 설정 | chore/21-local-mysql |
| 긴급 중복 결제 수정 | hotfix/22-duplicate-payment |

- 유형과 설명은 영문 소문자, 단어 사이는 하이픈을 사용한다.
- 공백·한글·밑줄·의미 없는 이름을 사용하지 않는다. 예: feature/test, feature/jung-work 대신 업무가 보이는 이름을 쓴다.
- GitHub Issue를 사용하는 경우 작업번호는 Issue 번호다. 1~9는 01~09로 표시하고 10 이상은 그대로 표시한다.
- Issue를 사용하지 않는 단계에서는 중복되지 않는 작업 순번을 사용한다. 순번을 실제 Issue 번호인 것처럼 PR 본문에 연결하지 않는다.
- PR 번호는 브랜치 생성 후 생기므로 브랜치 작업번호와 같아야 하는 것은 아니다.
- 이미 공유한 브랜치는 오탈자 수정 때문에 임의로 이름을 바꾸지 않는다. PR·원격 추적 관계를 확인한다.

## 4. 커밋 메시지

기본 형식: type: 한글 요약

| type | 사용 기준 | 예시 |
|---|---|---|
| feat | 사용자 기능·업무 동작 추가 | feat: 회원가입 기능 구현 |
| fix | 잘못된 동작 수정 | fix: 부분 환불 수량 초과 검증 수정 |
| refactor | 동작을 유지하는 코드 구조 개선 | refactor: 결제 확정 공통 로직 분리 |
| test | 테스트 추가·수정 | test: 포인트 원장 통합 테스트 추가 |
| docs | 문서만 변경 | docs: Git 컨벤션 작성 |
| chore | 빌드·의존성·환경·도구 설정 | chore: 로컬 MySQL 연결 설정 추가 |
| style | 동작 변경 없는 공백·정렬·포맷 | style: 주문 서비스 import 정리 |
| perf | 동작 목적을 유지하는 성능 개선 | perf: 주문 목록 조회 N+1 개선 |
| ci | CI/CD 파이프라인 변경 | ci: Gradle 테스트 워크플로 추가 |
| revert | 기존 변경을 되돌리는 이력 | revert: 결제 확정 변경 되돌림 |

### 제목 규칙

- type은 소문자로 쓰고 콜론 뒤에 공백 한 칸을 둔다.
- 요약은 무엇이 바뀌었는지 한글로 작성한다. 불필요한 마침표·이모지는 넣지 않는다.
- 제목은 가급적 50자 이내로 작성한다. 상세 이유는 본문에 적는다.
- 프로젝트 초기 커밋의 chore: 프로젝트 초기 설정 형식을 이어간다.
- scope는 기본 형식에 넣지 않는다. 같은 저장소에서 feat: 형식과 feat(order): 형식을 임의로 섞지 않는다.
- update, 수정, 작업 완료, 코드 변경처럼 변경 대상이 보이지 않는 제목은 피한다.
- Entity·DTO를 추가했는지보다 그 변경이 수행하는 업무를 기준으로 제목과 type을 정한다.
- 기능과 그 테스트를 한 커밋으로 묶었다면 주목적인 feat를 사용한다. 테스트만 보완하면 test를 사용한다.
- API 계약을 실제 동작과 함께 바꾸는 커밋은 업무 목적에 따라 feat·fix를 사용하고 문서 변경도 본문에 설명한다. docs는 문서만 변경할 때 사용한다.

### 본문·이슈 연결

간단한 변경은 제목만 작성해도 된다. 정책·구조·예외 처리 변경에는 제목 다음 빈 줄을 두고 이유와 결과를 적는다.

```text
fix: 취소된 주문의 지연 승인 보상 처리

결제 전 취소 후 도착한 승인이 내부 FAILED 상태 검사로 차단되던 문제를 수정한다.
외부 승인 확인과 보상 취소를 먼저 수행하고 재고를 중복 복구하지 않는다.

Refs: #22
```

- Refs는 실제 관련 Issue가 있을 때만 적는다.
- Issue 자동 종료는 PR 본문에서 Closes #22 같은 문구로 연결한다. PR의 base와 저장소 기본 브랜치에 따라 자동 종료 시점이 달라질 수 있으므로 develop PR을 병합했다고 자동 종료를 단정하지 않는다.
- main으로 통합한 뒤 Issue 상태를 확인하고 필요한 경우 직접 완료 처리한다.
- 실제 외부 API 검증을 하지 않았다면 본문에 검증 완료라고 쓰지 않는다.

## 5. 커밋 단위와 포함 파일

- 한 커밋은 설명할 수 있는 한 가지 목적을 갖는다. 작은 커밋을 목표로 하되 모든 클래스마다 나누지는 않는다.
- 예: 회원가입 요청·Entity·Service·Controller와 관련 테스트는 하나의 기능 단위로 묶거나 이해 가능한 단계로 나눌 수 있다.
- 동작 수정과 관계없는 대규모 포맷 정리·파일 이름 변경은 별도 작업으로 분리한다.
- 커밋 전에 스테이징된 내용이 의도한 결과인지 확인한다. 수정 파일 목록만 보고 본문까지 모두 스테이징되었다고 가정하지 않는다.
- 필요한 설정·테스트·명세 변경이 빠져 다른 환경에서 재현할 수 없는 커밋을 만들지 않는다.
- Gradle Wrapper 스크립트·설정·필수 wrapper JAR는 빌드 재현에 필요한 추적 파일이다. 일반 생성 산출물과 구분한다.
- build/, .gradle/, 개인 IDE 상태, 로그, 실제 비밀 설정·토큰·API 키·DB 비밀번호는 커밋하지 않는다. 기존 .gitignore·.gitattributes를 확인한다.
- 비밀값을 잘못 올렸다면 파일에서 지우는 것만으로 노출이 해소되지 않는다. 해당 비밀값을 폐기·교체하고 필요한 이력 대응을 별도로 진행한다.
- 이미지·다이어그램을 수정했으면 연결된 Markdown 링크와 실제 파일명도 확인한다.

## 6. 작업 시작과 push 예시

아래는 사용자가 직접 실행할 때 참고하는 예시다. 이 문서가 명령을 실행했다는 뜻은 아니다.

### 작업 시작

현재 변경을 먼저 확인한다. 미커밋 작업이 있으면 의도적으로 커밋하거나 보관한 뒤 진행한다. 작업을 없애기 위해 reset --hard를 사용하지 않는다.

```bash
git status
git switch develop
git pull --ff-only origin develop
git switch -c feature/01-member-signup
```

- pull --ff-only가 실패하면 로컬과 원격 이력이 갈라졌는지 확인한다. 강제 덮어쓰기로 해결하지 않는다.
- 이미 같은 이름의 작업 브랜치가 있으면 새로 만들지 않고 해당 작업과 관계를 먼저 확인한다.

### 변경 확인·커밋·push

아래 경로는 예시다. 실제로 수정한 파일 중 해당 커밋에 넣을 경로를 선택한다.

```bash
git diff
git add src/main/java/com/example/commercepaymentsystem/domain/member
git diff --cached
git commit -m "feat: 회원가입 기능 구현"
git push -u origin feature/01-member-signup
```

- 테스트·공통 코드·관련 문서도 변경했다면 해당 경로를 별도로 스테이징하고 내용을 확인한다.
- git add .은 모든 변경이 같은 목적이고 비밀값·개인 파일이 없음을 확인한 경우에만 사용한다.
- 최초 push 이후 같은 브랜치는 git push로 갱신할 수 있다. upstream 설정이 올바른지 확인한다.
- 일반 커밋은 기준을 만족하는 작업 단위마다 수행한다. push 횟수만으로 문서 갱신 여부를 결정하지 않는다. 정책·API·스키마가 바뀐 작업에서 관련 문서를 함께 갱신한다.

## 7. Pull Request 규칙

### PR 대상과 제목

- 일반 작업 PR: base=develop, compare=작업 브랜치.
- 기준 버전 반영 PR: base=main, compare=develop.
- 긴급 수정 PR: base=main, compare=hotfix 브랜치.
- 제목은 커밋과 같은 type: 한글 요약 형식을 사용한다. 예: feat: 회원가입 기능 구현.
- PR을 만들 때 base·compare와 변경 파일을 다시 확인한다. 기능 PR이 main으로 향하는 실수를 방지한다.
- 작성 중인 작업도 Draft PR로 공유할 수 있다. 완료·테스트 상태를 실제와 맞게 표시한다.

### PR 크기와 설명

- PR 하나는 한 가지 목적을 설명할 수 있어야 한다. 구현·검증·문서가 같은 업무에 속하면 함께 포함한다.
- 설명은 검토자가 대화를 보지 않아도 이해할 수 있게 문제와 변경 후 동작을 먼저 적는다.
- 구현 방법을 나열하기보다 중요한 정책·트랜잭션 경계·호환성 변경을 설명한다.
- 실제 실행한 테스트와 결과를 적는다. 미실행이면 사유와 남은 확인을 적는다.
- 잠금·중복 처리·외부 실패처럼 결제 정합성에 영향이 있는 변경은 검토해야 할 경계를 짚는다.

### 복사해서 쓸 PR 본문

```markdown
## 변경 내용

- 어떤 문제를 해결했고 동작이 어떻게 달라졌는지 적습니다.

## 검증

- 실행한 명령·테스트와 결과를 적습니다.
- 미실행 검증은 사유와 남은 확인을 적습니다.

## 관련 문서·이슈

- 변경한 API·ERD·프로젝트 현황 문서를 적습니다.
- 실제 관련 Issue가 있을 때 Refs: #번호 또는 Closes #번호를 적습니다.

## 검토할 부분

- 정책·호환성·트랜잭션·복구 등 확인이 필요한 내용이 있을 때 적습니다.
```

- 이 템플릿은 문서에 제공한 예시다. .github/pull_request_template.md 파일이나 GitHub 설정이 자동으로 추가되지는 않는다.
- 해당 없는 항목은 삭제한다. 작은 문서 수정에 빈 항목을 채우기 위한 설명을 늘리지 않는다.

## 8. 병합 방식

| PR 방향 | 기본 병합 방식 | 이유 |
|---|---|---|
| 작업 브랜치 → develop | Squash and merge | 작업 중 커밋을 목적별 한 커밋으로 통합 |
| develop → main | Create a merge commit | 두 장기 브랜치의 공통 이력과 통합 단위 유지 |
| hotfix → main | Squash and merge | 긴급 수정 단위를 하나로 기록 |
| hotfix 반영 후 main → develop | Create a merge commit | 긴급 수정 이력을 개발 브랜치에 동기화 |

- Squash 커밋 제목은 PR의 type: 요약을 기준으로 확인하고 필요한 경우 수정한다.
- develop → main은 반복해서 통합하는 장기 브랜치이므로 매번 Squash하지 않는다. 원본 커밋과의 공통 이력이 유지되도록 한다.
- 병합 전 충돌·미해결 리뷰·실행 가능한 필수 검증을 확인한다. CI가 아직 없다면 자동 검증이 완료됐다고 표현하지 않는다.
- 혼자 개발할 때도 PR diff를 직접 읽고 검증 결과를 확인한다. 필수 승인자 설정 때문에 본인이 영원히 병합할 수 없는 구성을 만들지 않는다.
- GitHub 설정이 위 병합 방식을 허용하는지 확인한다. 선형 이력 강제는 merge commit 정책과 충돌하므로 그대로 함께 켜지 않는다.
- 병합된 작업 브랜치는 더 작업하지 않고 정리한다. 후속 작업은 최신 develop에서 새 브랜치를 만든다.
- main·develop은 삭제하지 않는다. 로컬 작업 브랜치를 삭제하기 전 미push 커밋과 남은 변경을 확인한다.
- Squash 후에는 원본 작업 브랜치 커밋이 일반 merge와 다르게 보일 수 있다. 삭제가 거부되었다는 이유만으로 이력을 확인하지 않고 강제 삭제하지 않는다.

## 9. 충돌·동기화·되돌리기

- 충돌이 나면 어느 업무 변경을 함께 유지해야 하는지 확인한다. Incoming 또는 Current를 파일 전체에 일괄 적용하지 않는다.
- 공유 작업 브랜치를 최신 develop과 맞출 때는 develop을 작업 브랜치로 merge하는 방식을 기본으로 한다. 이미 공유한 이력을 임의로 rebase하지 않는다.
- 충돌을 해결한 뒤 금액·상태·중복 처리·관련 명세가 여전히 일치하는지 검증한다.
- main·develop에 force push하지 않는다. 일반 작업에서도 강제 갱신을 기본 해결책으로 사용하지 않는다.
- 공유한 커밋을 되돌릴 때는 기존 이력을 지우는 reset 대신 revert 변경을 새 PR로 반영하는 것을 기본으로 한다.
- merge commit의 revert는 부모 선택 등 별도 판단이 필요하다. 일반 커밋을 되돌리는 명령을 그대로 적용하지 않는다.
- develop → main 반영을 되돌렸다면 develop에 같은 커밋이 남아 있을 수 있다. 두 브랜치의 상태와 이후 재반영 방식을 함께 정리한다.
- hotfix를 main에 반영한 뒤에는 main → develop 동기화 PR을 만든다. 수정 누락으로 다음 통합 때 버그가 재발하지 않게 한다.

## 10. 변경 문서와 검증 기록

| 변경 대상 | 함께 확인할 문서 |
|---|---|
| 경로·요청·응답·오류 코드 | docs/API_SPEC.md |
| 테이블·컬럼·관계·제약조건 | docs/erd/ 및 관련 ERD 문서 |
| 주문·결제·환불 흐름 | docs/flowcharts/ 및 관련 설명 |
| 코드 작성 기준 | docs/CODE_CONVENTION.md |
| 브랜치·커밋·PR 정책 | docs/GIT_CONVENTION.md |
| 완료 작업·검증·미해결·다음 단계 | docs/PROJECT_CONTEXT.md |

- 문서만 바꾼 PR은 링크·명칭·예시·정책의 일관성을 확인한다. Java 코드 변경이 없는데 애플리케이션 테스트를 실행했다고 적지 않는다.
- Java 기능 변경은 변경 범위에 맞게 테스트한다. Windows Gradle 예: .\gradlew.bat test.
- 코드 검토, 정적 검사, 단위 테스트, DB 통합 테스트, 실제 PG 연동 검증을 구분해 기록한다.
- 스테이징 이후 같은 파일을 다시 수정했다면 추가 변경이 다음 커밋에 포함되는지 확인한다.
- 원격 push·GitHub PR·병합 상태는 실제 결과를 확인한 범위만 기록한다.

## 11. GitHub 설정 시 적용할 기준

- main·develop에 직접 push하는 대신 PR을 사용하도록 보호 규칙 또는 ruleset을 검토한다.
- force push와 브랜치 삭제를 제한한다.
- CI를 만든 뒤 실제 check 이름으로 필수 검사를 지정한다. 존재하지 않는 검사를 필수로 걸지 않는다.
- 솔로 프로젝트에서는 본인의 PR을 스스로 승인할 수 없는 제약을 고려해 필수 승인 수를 설정한다.
- 저장소 공개 범위·요금제·권한에 따라 사용할 수 있는 보호 설정이 다를 수 있으므로 적용 화면에서 확인한다.
- PR 병합 방식에서 Squash와 merge commit을 허용하고 8절의 방향별 정책을 지킨다.
- 기본 브랜치 이름과 PR 대상은 별개다. GitHub 기본 브랜치가 무엇이든 일반 기능 PR의 base를 develop으로 직접 확인한다.

이 절은 설정 기준이며 현재 저장소에 보호 규칙·CI·PR 템플릿을 적용했다는 뜻은 아니다.

## 12. AGENTS.md와 프로젝트 현황에 연결하기

AGENTS.md의 작업 시작 전 항목에 다음 문장을 추가할 수 있다.

> Git 작업 전 docs/GIT_CONVENTION.md와 현재 브랜치·변경 상태를 확인한다. 커밋·push·merge는 사용자가 요청한 범위에서만 수행한다.

PROJECT_CONTEXT.md에는 문서를 실제 추가한 후 다음처럼 기록할 수 있다.

> docs/GIT_CONVENTION.md에 main·develop·작업 브랜치 흐름, 커밋 메시지, PR 본문, 병합 방식과 검증 기록 기준을 정리했다. 문서 추가와 실제 develop 생성·원격 추적·보호 규칙·CI 설정 완료 여부는 구분해 기록한다.

## 13. 공식 참고 문서

- [Git merge](https://git-scm.com/docs/git-merge) — 병합·충돌과 merge 동작.
- [GitHub 병합 방식](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/configuring-pull-request-merges/about-merge-methods-on-github) — merge commit·Squash·rebase의 차이.
- [GitHub Issue와 PR 연결](https://docs.github.com/en/issues/tracking-your-work-with-issues/using-issues/linking-a-pull-request-to-an-issue) — Issue 연결과 종료 키워드의 적용 조건.
- [GitHub 보호 브랜치](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-protected-branches/about-protected-branches) — PR·검사·승인·보호 설정.

type 목록, 한글 제목, 작업 브랜치 번호와 방향별 병합 정책은 우리 프로젝트의 운영 기준이다. 이를 Conventional Commits 전체 규격을 자동 준수하거나 semantic versioning·릴리스 자동화가 이미 적용된 것으로 해석하지 않는다.
