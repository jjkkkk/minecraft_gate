# CharacterGate 인수인계

## 2.12.1-beta.2 · CharacterMap 1.11.1-beta.2 지도 수정
fix/atlas-boundaries · 2.12.1-beta.1 기반 클라이언트 수정. JDK 25 클라이언트 빌드 및 tests/cgmap/AtlasCheck.java 통과. 전체 지도와 미니맵 경계, 유적 핀 및 호버는 게임에서 확인 필요. 베타 게시 완료. Actions 52463721026, 설치·복구 검사 6건과 공개 ZIP 재다운로드 원본 일치 확인. 정식 배포는 실사용 확인 후 대기.

## 2.12.1-beta.1 · fix/shulker-right-click · #12 B2
Gate 2.12.1-beta.1과 Map 1.11.1-beta.1을 함께 사용한다. f696b4f에 셜커 전환 경로와 회귀 검사 추가. 검증 내역은 CHANGELOG.md 참고. 베타만 승인, 실사용 확인 및 최종 배포 대기.

## 2.12.0 · jjkkkk/minecraft_gate · #10
Paper/Fabric 26.2, JDK 25, Gate 2.12.0, Map 1.11.0, Enchants 2.1.2-ko.12. feature/2120에서 기본 3건과 선택 2·5·6 및 Q 보호. 사용자 병합·공개 승인. 검증 결과는 BUGS.md, 배포 상태와 PR은 #10 참조.
BagLayout/StorageMixin은 배낭 좌표, Portable은 보관함 저장과 전환, Gate/DropGuardMixin은 잠금, TravelView/AtlasView는 지도 표시 담당. 기존 데이터 형식 유지. 다른 프로젝트와 운영 서버 변경 없음.
#1 댓글 7978317819까지 확인. 다음은 모드별 설정 관리 검토로 미승인. RadarMixin이 관리 서버의 몹 조회를 막는 점과 개인 설정의 외부 연동 동의 유지에 유의한다.

## 2.11.0 · [이슈 #8](https://github.com/jjkkkk/minecraft_gate/issues/8) · [PR #9](https://github.com/jjkkkk/minecraft_gate/pull/9) · [릴리스](https://github.com/jjkkkk/minecraft_gate/releases/tag/charactergate-v2.11.0)
jjkkkk/minecraft_gate, feature/2110, JDK 25, Paper/Fabric 26.2. 기본 A01~A13 제작·병합·공개 승인. 선택 제안 4건 및 운영 변경 제외. #1 댓글 7946167577까지 확인. Gate 2.11.0, Enchants 2.1.2-ko.12, Map 1.10.0.
Portable은 Ax 원본과 물리 아이템 보존, Policies와 Settings·External·LiveOptions는 OP 정책과 제한된 외부 설정 연동, Grid는 합산과 슬롯 표시, TravelView는 이동석 지도, addon/Enchant와 Reward는 잔불과 마법책 담당. 설치 전 INSTALL.md 확인. 승인받은 기본 동작 중 Ax 원본 접근은 읽기 전용으로 제한했다.
H2/SQLite 각각 23묶음, 클라이언트 계산 및 설치 도구 검증은 BUGS.md 참조. 다음은 운영 복사본·클라이언트 실기 확인, 추가 개발 승인 대기. 다른 프로젝트 변경 없음.

## 2.10.0 · [제작 #6](https://github.com/jjkkkk/minecraft_gate/issues/6) · [배포](https://github.com/jjkkkk/minecraft_gate/releases/tag/charactergate-v2.10.0)
jjkkkk/minecraft_gate, JDK 25. Gate 2.10.0, CharacterMap 1.9.0, CustomEnchants 2.1.2-ko.11 유지. R18~R22·R24·P01·P12·P13 및 선택 1·4·9·10 제작과 검증 후 병합·공개 승인. 운영 서버 변경 없음.

gate/Starlight.java는 충전과 광원 청크 데이터, cgmap/Glow.java는 시각화 담당. Backpacks와 StorageMixin은 기존 저장 인덱스 45~62를 확장 줄로 전송한다. 구 클라이언트는 페이지 유지. catalog/Synced, ReiIdentity, ReiCatalog에서 서버 목록과 PDC 종류를 사용한다. 실제 레지스트리 유지.

Paper 26.2-135 두 회 18묶음씩, 설치·복구 6건 통과. 실기 미검증은 BUGS.md 참조. 마지막 요청은 메모장 #1 댓글 7945013939. 다음은 셜커 통합과 아이콘 툴팁, JourneyMap 우선. 별도 승인 대기. AxShulkers 운영 DB 보존. 다른 프로젝트 변경 없음.

## 2.9.0 · [요청 #4](https://github.com/jjkkkk/minecraft_gate/issues/4)
[PR #5](https://github.com/jjkkkk/minecraft_gate/pull/5) 병합 6390f02. [2.9.0 배포](https://github.com/jjkkkk/minecraft_gate/releases/tag/charactergate-v2.9.0), Actions 50990613448 첨부. 다시 내려받아 원본과 일치 및 압축 무결성 확인. 운영 미변경.

기준 8bab33f 및 R01 52999d9, R04 4ddef99 포함. 제작·병합·배포 승인. 운영 서버 제외. 메모장 #1 마지막 확인 댓글 7863517033. 타 프로젝트 변경 없음.
Backpacks.java에서 item_id, counts, favorite-pack과 다중 수집 처리. InputSupport와 KeyboardAccess에서 물리 키 보완. INSTALL.md에 조작과 복원 방법 기록. 대용량 적용 뒤 이전 JAR만 설치 금지.
Paper 26.2-135 14묶음, 설치 도구 6건. Fabric API 0.161.2, JourneyMap 6.0.12, REI 26.2.820, JEI 30.48.0.244, Architectury 21.2.14 및 21.2.15 컴파일. 미검증 범위 BUGS.md 참조. 다음은 V01 실기 및 R14 레지스트리 제약 검토. 추가 제작 미승인.

## 과거 기록

## R01·R04 로컬 작업 · work/r01-r04
승인 범위는 두 항목 작업과 커밋까지. push, PR, 병합, 배포, 운영 변경 없음. 공개 버전은 2.8.0 유지. 기준 main 8bab33f, 메모장 #1. 타 프로젝트 영향 없음.
- R01 커밋 52999d9. BUILD.md 및 dependencies.lock 참조. .deps에 외부 라이브러리를 준비한 별도 작업 폴더에서 releases 없이 빌드. Paper 26.2 빌드 135에서 9묶음 통과. 외부 인증 공개키와 버전 조회 실패. 복원본 전체 동작 일치, 실제 로그인, Fabric 화면 및 Windows 실기 미확인.
- R04 manage.py와 INSTALL.md 참조. python3 tests_manage.py 6건 통과. 테스트 월드와 설정 복사본에서 2.7.8 설치 후 로컬 재빌드로 교체 및 복원. 128개 항목 경로 및 파일 해시 일치. 전체 백업 공간과 서버 종료 필요. 기존 공개 ZIP에는 설치 도구가 없다.
- 다음 우선순위 R14 → R13 → B08 → R12 → R15. 기타 V01 등 일반 예정. 후속 작업 승인 대기.

## 2.8.0 배포 기록

## 최신 진행 · #2 · feature/280-controls
2.8.0 1차 13건 구현. PR #3 병합 및 charactergate-v2.8.0 공개 완료. Actions 50982012284로 첨부 후 다운로드 원본 일치 및 ZIP 검사 통과. 메모장 #1 댓글 7863517033 반영. R15 전체 단축키는 새 요청으로 후속 등록. 다른 프로젝트 변경 없음.
- Java 25, Python 3, unzip. SERVER_CP에 Paper 26.2와 서버 내부 클래스 및 라이브러리, CLIENT_CP에 Minecraft Fabric 26.2, JNA, Mixin, REI 26.2.820, JourneyMap 6.0.12 등 의존성을 지정하고 bash build.sh all 실행. 기존 2.7.8 JAR에 gate, MiningGesture, PatchTree, cgmap 변경분을 합쳐 .build에 설치 ZIP 생성. 전체 소스 복구는 R01.
- probe/Verify는 월드를 변경하므로 폐기용 Paper에서만 사용. 빌드 135에서 재시작, 두 페이지와 5회 배낭·50회 모듈 강화, 보존, 이동·잠금·정렬, 회수, 채굴 내구도, 벌목 전환, 진단 등 9묶음 통과. 인증 공개키 조회 실패로 실제 접속은 검증하지 않음.
- Windows 한영, E/B 버튼과 드래그, 실제 벌목, REI 표시 순서, JourneyMap 배율은 실기 필요. 가까운 8개 지역은 지형에 따라 정사각형과 다를 수 있음. 모듈 다중 실행은 B08.

## 이전 기록

- 프로젝트 정보 — [jjkkkk/minecraft_gate](https://github.com/jjkkkk/minecraft_gate), main. Java 25, Paper 26.2 빌드 135, Fabric 26.2.
- 현재 버전 — [2.7.8 공개 릴리스](https://github.com/jjkkkk/minecraft_gate/releases/tag/charactergate-v2.7.8). 서버 plugins에 Gate 2.7.8과 CustomEnchants 2.1.2-ko.9, 클라이언트 mods에 CharacterMap 1.6.5. 설치 ZIP 다운로드와 원본 일치 확인. 별도 전체 소스 ZIP 없음.
- 주요 기능 — 배낭 6단계, 모듈 강화·필터·회수, 채굴 전환, 인벤토리 정렬·잠금·이동, 이동석과 지도 연동.
- 소스 구조 — 현재 releases/에 기존 ZIP, .github/workflows/release-asset.yml에 태그별 업로드 절차가 있다. 기존 ZIP 경로에 의존하므로 배포 전환 전 삭제하지 않는다. 전체 소스는 GitHub에 없다. 기존 클라우드가 남아 있다면 /workspace/work/v278 아래 gate/Backpacks.java(서버), MiningGesture.java(채굴), cgmap/(클라이언트), Sprites.java(아이콘), probe/Verify.java(테스트), pack.py(이전 JAR에 변경 클래스 병합)를 확인한다. 개발 ZIP은 변경분 중심이며 독립 빌드용 전체 소스로 간주하지 않는다.
- 변경 내역 — [CHANGELOG.md](CHANGELOG.md). 최근 작업은 관리 문서 도입만 수행했다.
- 검증 결과 — 2.7.8 당시 Paper에서 배낭 5단계, 모듈 50개 조합, 두 페이지·설정 보존과 재시작, 사망 회수, 잠금·정렬·엔더 상자 이동, 채굴 추가 마모 없음, 서버 전송 경로 통과. JourneyMap 6.0.11과 6.0.12 대상 컴파일 통과.
- 알려진 문제 — Windows 입력과 실제 클라이언트 화면은 [BUGS.md](BUGS.md) 참조. 서버 전송 성공만으로 실제 표시 성공을 판단하지 않는다.
- 제작 예정 목록 — [ROADMAP.md](ROADMAP.md)의 R01~R04, B04(한영 전환과 무관한 이동), V01.
- 사용자 요구사항 — B키 호버, 웅크려 허공 우클릭 채굴 전환, 강화 시 데이터 보존, 완전 공허 회수 실패 시 소실, 기본 자석 반경 4, 캐릭터별 36칸 잠금 유지. 운영 서버 직접 수정 금지.
- 다음 작업 — 신규 버전 미승인. 최신 GitHub 문서와 대화를 대조해 기본 명세와 번호가 있는 선택 개선안을 분리한다. 확인은 기본만 승인하며 번호와 제작 의사를 함께 받으면 해당 제안만 기본에 추가한다. 소스는 기존 구조로 커밋하며 소스 ZIP은 별도 요청 시에만 만든다.

## 실사용 피드백 수집 · 2026-12-19 09:08 UTC
- [프로젝트 메모장 마지막 댓글](https://github.com/jjkkkk/minecraft_gate/issues/1#issuecomment-7863517033)은 R09에 반영. 공통 메모장 댓글과 열린 프로젝트 PR 없음.
- B05~B08, R05~R13을 추가했다. 2.7.8 관련 코드 대조만 진행했고 실기 재현과 제작은 미승인 상태다. 프로그램·릴리스 변경과 다른 프로젝트 영향 없음.
- R14 독립 아이템 요청 추가. 2.7.8은 통·모듈별 재료·종이에 전용 모델과 데이터를 적용한다. 서버와 클라이언트 양쪽의 고유 ID 등록 방식은 미확정이며 제작 미승인.
- B08에 인벤토리 내 여러 배낭의 모듈 독립 작동 요청을 통합했다. 목록과 명세는 사용자 지정에 따라 작업량 점수 내림차순으로 표시한다. 제작 미승인.
- 2.8.0 명세 승인 대기. B08 왼쪽 위 우선 수집 규칙 추가. 프로젝트 자동 게시와 공통 별도 병합·배포 승인 규칙 충돌을 해당 단계 전에 확인한다. 소스 변경 없음.
- 2.8.0 1차로 범위 변경. ROADMAP 노란색 13건 54점만 승인 대기. 나머지 7건과 이전 선택안은 이번 기본 범위에서 제외. 소스 수정 없음.
