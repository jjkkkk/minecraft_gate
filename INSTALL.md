# CharacterGate 2.8.0 설치
서버와 게임을 종료하고 기존 JAR, 월드와 plugins 데이터 폴더를 함께 백업한다.
Paper 26.2의 plugins에 server/plugins 두 파일을, Fabric 26.2의 mods에 client/mods 한 파일을 넣고 각각 이전 버전 JAR을 제거한다. 기존 의존성과 설정은 유지한다. 복구 시 서버를 종료하고 같은 시점 백업을 함께 복원한다.

E에서 Alt+좌클릭으로 칸을 고정한다. 상자와 B 배낭에서 초록 ↑는 넣기, 빨강 ↓는 꺼내기다. 기본은 같은 종류, Shift는 전체다. Shift+좌클릭 드래그로 여러 칸을 이동한다. 장착 모듈은 Alt+우클릭으로 전환하고 우클릭으로 설정한다. OP는 /게이트진단 으로 진단 ZIP을 만든다.

## 자동 설치·업데이트·복구

Python 3.11 이상에서 설치 ZIP 안의 manage.py를 대상 폴더 밖으로 꺼낸다. 신뢰하는 ZIP만 사용한다. **게임과 서버를 먼저 종료한다.** --stopped는 사용자의 종료 확인이며 실행 중인 프로그램을 강제로 종료하지 않는다. 전용 인스턴스 최상위 폴더를 사용한다. 새 설치는 먼저 빈 폴더를 만든다. Paper와 Fabric 및 외부 의존 모드는 별도 준비한다.

아래에서 서버와 클라이언트는 각자 필요한 한 줄만 실행한다. Windows에서는 python3 대신 py -3을 사용할 수 있다.

```sh
python3 manage.py server "/경로/서버" CharacterGate-2.8.0-Paper26.2.zip --stopped
python3 manage.py client "/경로/게임" CharacterGate-2.8.0-Paper26.2.zip --stopped
python3 manage.py backup "/경로/서버" --stopped
python3 manage.py restore "/경로/서버" "/경로/.서버.cg-backups/snapshot-번호" --stopped
```

- 기존 파일명 규칙을 따르는 JAR만 교체한다. 임의로 이름을 바꾼 JAR은 중복 여부를 확인한다.
- 전체 폴더를 복사하므로 원본 크기 이상의 추가 공간이 필요하다. 연결된 폴더나 특수 파일은 중단한다. 설정, 캐릭터와 월드를 포함하는 백업은 비공개로 보관한다. 이전 백업을 자동 삭제하지 않는다.
- 복원은 해당 시점으로 전체 폴더를 되돌린다. 복원 직전 상태도 별도 보존된다. 외부 데이터베이스와 폴더 밖의 파일은 제외된다.
- 교체 오류 시 기존 폴더를 자동으로 되돌린다. 전원 차단으로 대상이 사라졌다면 실행을 멈추고 출력된 백업 폴더의 data를 기존 이름으로 되돌린다. 다른 작업이 실행 중이지 않은지 확인한 뒤 남은 빈 .이름.cg-lock 폴더를 제거한다.
