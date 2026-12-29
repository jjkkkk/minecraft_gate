# 변경 기록

## 2.12.1-beta.2 · CharacterMap 1.11.1-beta.2 지도 수정
전체 지도·미니맵 노란 구역 경계 상시 표시와 전체 지도 유적 핀 복구. 이동석 이름 설정 유지.

## CharacterGate 2.12.1-beta.1 · 휴대용 셜커 전환 테스트
- 휴대용 셜커에서 다른 셜커 또는 배낭을 우클릭할 때 전환 요청을 따로 처리한다. #12 B2 관련 수정이며 OP 어그로 기능은 제외했다.
- 서버와 게임을 종료하고 백업한 뒤 Paper 26.2 plugins의 Gate와 Fabric 26.2 mods의 CharacterMap을 함께 교체한다. CustomEnchants 2.1.2-ko.12는 변경 없음.
- Paper 25묶음을 통과한 코드와 베타의 클래스 파일이 일치한다. Fabric 클래스 로딩과 설치·복구 6건을 확인했다. 실제 마우스 조작은 실사용 확인이 필요하다.
- 휴대용 셜커를 열어 커서를 비우고 소지품의 다른 셜커와 배낭을 각각 우클릭한다. 재접속 후 내용물도 확인한다. 결과는 [체크리스트 B2](https://github.com/jjkkkk/minecraft_gate/issues/12)에 기록한다.

## CharacterGate 2.12.0 · 배낭과 셜커 전환, 지도 정리, 잠금 보호

- Paper 26.2 서버에 CharacterGate 2.12.0과 CustomEnchants 2.1.2-ko.12, Fabric 26.2 클라이언트에 CharacterMap 1.11.0을 사용한다. 서버와 게임을 종료하고 전체 백업한 뒤 ZIP의 server/plugins, client/mods를 구분해 교체한다.
- 배낭을 등급별 단일 화면으로 표시한다. 모듈 띠 오른쪽에서 접기·펼치기를 선택하면 클라이언트에 저장된다. 접어도 모듈은 작동한다.
- 커서를 비운 상태로 소지품의 다른 배낭·셜커를 우클릭해 전환한다. 현재 보관함은 초록 테두리로 강조한다. Shift+셜커 우클릭은 Ax 원본 열람용이다.
- Alt+좌클릭으로 잠근 칸에서 Q와 Ctrl+Q 버리기를 차단한다. 인벤토리를 닫아도 선택된 잠긴 칸을 보호한다. 잠금은 칸 기준으로 적용한다.
- 전체 지도의 서버 표식은 호버로 상세 정보와 전달된 경계를 표시한다. 가까운 이동석은 개수로 묶고 클릭 시 확대한다. 기존 이름 표시 설정을 존중한다. 개인 웨이포인트 데이터는 유지한다.
- 실제 게임 화면과 운영 DB는 미검증이다. Ax 원본은 읽기 전용이다. 운영 서버는 변경하지 않았다.
- Paper 26.2-135, AxShulkers 1.25.0 H2 및 SQLite 각각 25묶음, 설치·복구 6건, 화면 좌표 계산 432조합을 통과했다. Fabric Loader 0.18.5와 JourneyMap 6.0.12에서 관련 클래스 로딩을 확인했다. 실제 GUI와 다른 모드 조합은 추가 확인이 필요하다.

## CharacterGate 2.11.0 · 셜커 통합과 설정 관리

- 서버 Paper 26.2에 CharacterGate 2.11.0 및 CustomEnchants 2.1.2-ko.12, 클라이언트 Fabric 26.2에 CharacterMap 1.10.0을 설치한다.
- 배낭과 셜커는 소지품 우클릭 또는 호버 B로 열고, 웅크린 채 블록 우클릭으로 설치한다. 정렬·이동과 합산/슬롯 미리보기를 지원한다.
- ESC → 서버 설정에서 개인 표시와 키를 변경한다. OP는 항목별 변경 권한을 지정한다. 외부 설정 파일 적용은 신뢰하는 서버에서만 직접 켠다.
- 이동석 중심과 3×3·5×5 배율, 라벨 표시를 조정했다. 잔불은 방패에 새로 부여하며 기존 흉갑 효과를 유지한다. 휴식 보상에 잔불 방패를 추가하고 마법책 이름 중복을 수정했다.

### 업데이트 주의
서버를 종료한 뒤 월드·플레이어·플러그인 데이터와 Ax DB를 함께 백업한다. 기존 AxShulkers와 DB를 유지하고 복사본에서 먼저 확인한다. 원본은 셜커 위 Shift 우클릭으로 읽기 전용 조회한다. 이전 실패 시 두 저장소의 동시 사용을 막는다. AxShulkers 1.25.0의 일반 조작 일부를 Gate가 대체한다. 다른 버전과 운영 서버의 실제 데이터는 미검증이다.

Paper 26.2-135, Ax 1.25.0 H2·SQLite 각각 23묶음, 설치·복구 6건과 클라이언트 계산 시험 통과. 실제 Fabric 화면·한영 키·다른 모드 조합은 추가 확인이 필요하다. 외부 파일 지원은 단순 표시 항목에 한정되며 모든 모드 설정을 강제할 수는 없다.

[설치 및 복구](https://github.com/jjkkkk/minecraft_gate/blob/charactergate-v2.11.0/INSTALL.md) · [검증과 제한](https://github.com/jjkkkk/minecraft_gate/blob/charactergate-v2.11.0/BUGS.md)

## CharacterGate 2.10.0 · 별빛 지팡이와 배낭 확장

- Paper 26.2 서버용 CharacterGate 2.10.0과 CustomEnchants 2.1.2-ko.11, Fabric 26.2 클라이언트용 CharacterMap 1.9.0을 포함한다.
- 별빛 지팡이는 10/256에서 시작한다. 바닥 우클릭으로 밝기 14 광원을 놓는다. 염료 혼색, 기본·숨쉬기·투명 모드, 청크별 한도를 지원한다. 재료와 조작은 INSTALL.md 참조.
- 다이아몬드와 네더라이트 배낭은 새 모드에서 54·63칸을 한 화면에 표시한다. 기존 두 번째 페이지는 위쪽 확장 줄에 있다.
- Paper 내부 ID, 접속 시 제작 정보 전송, REI 제작과 사용처 분리를 적용했다. 실제 바닐라 ID는 유지한다.
- 기존 서버와 게임을 종료하고 월드·플러그인 데이터·기존 JAR을 백업한 뒤 ZIP의 server/plugins와 client/mods 내용을 각 위치에 설치한다. 중복 JAR을 제거한다.
- 별도 Paper 테스트 서버 및 설치 도구에서 검증했다. 실제 Fabric 화면, REI R/U, 셰이더, 보호 플러그인 호환은 실기 확인이 필요하다. AxShulkers 이전과 JourneyMap 후속 작업은 포함하지 않는다.

[설치와 복구](https://github.com/jjkkkk/minecraft_gate/blob/charactergate-v2.10.0/INSTALL.md) · [검증 기록](https://github.com/jjkkkk/minecraft_gate/blob/charactergate-v2.10.0/BUGS.md)

## CharacterGate 2.9.0 · 배낭과 한영 입력

서버 plugins에 CharacterGate 2.9.0과 CustomEnchants 2.1.2-ko.11, 클라이언트 mods에 CharacterMap 1.8.0을 함께 적용하세요. Paper 26.2, Fabric 26.2용입니다.

**업데이트 전 월드와 설정을 통째로 백업하세요.** 대용량 수량은 별도 저장됩니다. 이전 버전으로 돌아갈 때는 이전 데이터와 JAR을 함께 복원하세요. 설치 ZIP의 INSTALL.md와 manage.py를 참고하세요.

- 최대 512개 대용량 모듈, 자동 분배와 공간 부족 시 해제 차단
- 여러 배낭의 자동 기능, 필터와 켜짐 설정 복사, 별 버튼으로 기본 배낭 지정, 모듈 상태 표시
- 용량별 화면과 페이지, Windows 한영 입력 보완, Paper 전용 식별자와 정렬·사용 구분
- 세 구성품 소스 빌드 및 설치·백업·복원 도구 포함

### 검증과 제한
Paper 26.2 빌드 135 테스트 14묶음 및 설치 도구 테스트 6건 통과. 512개 저장·재시작·반출입, 2+10 분배, 55회 모듈 강화 확인. 테스트 서버에서 외부 인증키 조회 실패로 실제 온라인 로그인은 확인하지 못했습니다.

Paper의 바닐라 기반 재료를 유지하고 전용 식별자를 사용합니다. Minecraft 등록 ID 자체는 변경되지 않습니다. 54칸과 63칸 배낭은 각각 45+9, 45+18칸으로 표시합니다. Windows 한영 전환, 실제 Fabric 화면·REI·JourneyMap과 다른 모드의 입력 호환성은 실기 미검증입니다. 일부 소스는 이전 배포본에서 복원했습니다.


## 2.9.0 포함 · R01·R04
- 세 구성품 소스 및 리소스 복원. 기존 배포 JAR 없이 빌드하고 외부 의존성 해시 기록.
- 설치 ZIP에 종료 상태에서 사용하는 설치·업데이트·백업·복원 도구 추가. 전체 폴더 복제와 교체 실패 시 복구 지원.

## [2.8.0](https://github.com/jjkkkk/minecraft_gate/releases/tag/charactergate-v2.8.0) · 배포 완료
- Gate 2.8.0, Enchants 2.1.2-ko.10, Map 1.7.0. 조작은 [설치 안내](INSTALL.md) 참조.
- 상자·배낭·E 화면 정렬, 잠금, 같은 종류 및 전체 이동과 Shift 드래그. 모듈 이름·설명·상태 점과 채굴·벌목 표시 개선.
- Windows 강제 영문 전환 제거와 이동키 보완. REI 목록 앞쪽 배치 및 검색, 이동석 중심과 가까운 주변 8개 표시.
- 진단 로그 순환 및 OP 내보내기. 변경 소스는 저장소에, 설치 ZIP은 릴리스에 분리.


## 미배포
- 기본 명세와 선택 개선안의 승인 범위를 분리했다. 소스 ZIP 자동 배포 계획을 철회하고 별도 요청 시에만 생성하도록 지침을 변경했다.
- 제작 요청, 승인, 오류, 배포 및 인수인계를 관리하는 문서 5개 도입. 실행 파일 변경 없음.

## [2.7.8](https://github.com/jjkkkk/minecraft_gate/releases/tag/charactergate-v2.7.8)
- 모듈 키트 분리, 회수 반경 차등, 미리보기, 캐릭터별 잠금과 정렬·이동, 레트로 리소스.
- REI 제작법 전송, 한글 입력 복원, JourneyMap 표시 개선. 실기 확인은 [오류 기록](BUGS.md) 참조.

## [2.7.7](https://github.com/jjkkkk/minecraft_gate/releases/tag/charactergate-v2.7.7)
- 웅크려 허공 우클릭 채굴 전환, 자동 압축·보충·제련, 모듈 필터와 제작 안내 개선.

## [2.7.6](https://github.com/jjkkkk/minecraft_gate/releases/tag/charactergate-v2.7.6)
- 사망 회수 모듈 추가.

## [2.7.5](https://github.com/jjkkkk/minecraft_gate/releases/tag/charactergate-v2.7.5)
- Paper 26.2 배포본 보존.
