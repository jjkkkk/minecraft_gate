# 소스 빌드와 검증

기준은 2.8.0 배포본이다. 기존 작업 소스를 유지하고 누락된 Java는 배포 클래스에서 Vineflower 1.11.2로 복원해 타입, 반복문, 예외 처리 및 Mixin 캐스트를 수정했다. 원본 주석과 변수명, 모든 동작이 동일하다고 보장할 수 없다. resources는 배포 JAR에서 분리했다. 서버의 사용자 설정 파일을 넣지 않는다.

## 준비

Linux 또는 WSL에서 JDK 25, Bash, Python 3.11 이상을 사용한다. 외부 라이브러리는 별도로 준비한다. dependencies.lock에 검증 시 사용한 파일 이름과 SHA-256을 기록했다. 로컬 파일명은 달라도 된다.

- 서버는 Paper 26.2 빌드 135 libraries, PlaceholderAPI 2.11.6, JetBrains annotations 26.0.2를 사용한다.
- 클라이언트는 Minecraft 26.2 client와 libraries, Fabric Loader 0.18.5, Mixin, Fabric API 내부 모듈, JourneyMap 26.2-6.0.12와 내장 라이브러리, Architectury 21.2.14, REI 26.2.820, JEI 30.48.0.244를 사용한다. 중첩 JAR은 미리 풀어 둔다.

외부 JAR이 있는 폴더 경로를 공백으로 구분해 전달한다. 준비 후에는 네트워크와 이전 프로젝트 JAR 없이 빌드할 수 있다.

```sh
python3 prepare.py /path/to/server/libraries /path/to/client-libs /path/to/extra-libs
bash build.sh all
```

prepare.py는 일치하는 라이브러리를 .deps/server와 .deps/client로 복사한다. 직접 준비할 때는 SERVER_CP, CLIENT_CP 환경변수로 클래스 경로를 지정할 수 있다. server, client 인수는 개별 컴파일용이다. all은 .build/dist에 JAR 세 개와 .build에 로컬 검증용 ZIP을 만든다. 공개 배포 시 버전 갱신이 필요하다.

gate는 Gate, dev와 addon 및 MiningGesture.java는 Enchants, cgmap과 cafe는 Map에 포함된다. package.py에서 이전 배포본을 참조하지 않는다. 리소스와 배포 파일명은 버전을 함께 변경한다.

## 회귀 테스트

PAPER_INTERNAL에 Paper 내부 서버 JAR 경로를 설정하면 Verify.jar도 별도로 빌드한다. 월드를 수정하고 서버를 종료하므로 외부 접속이 차단된 폐기용 서버에서만 테스트한다. 서버 플러그인 2개와 Verify.jar를 함께 넣고 재시작 전후 로그에서 RecoveryProbe PASS와 예외를 확인한다. 운영 환경과 배포 ZIP에는 Verify.jar를 넣지 않는다.

## 2.11.0 추가 검증
테스트 전용 Paper에 AxShulkers 1.25.0을 함께 설치하면 probe/Verify.java에서 임시 UUID를 이용한 DB 이전과 중복 차단 시험을 추가로 수행한다. 운영 데이터에서는 실행하지 않는다. H2와 SQLite 각각 서버를 종료하고 시험 설정을 바꿔 실행했다. 클라이언트 계산 검증은 빌드 후 아래와 같이 실행한다.

```sh
mkdir -p .build/ui211
javac -proc:none -cp '.build/client:.deps/client/*' -d .build/ui211 probe/CheckClient.java probe/GridTest.java
(cd .build && java -cp 'client:ui211:../.deps/client/*:../.deps/server/*' cgmap.GridTest)
```
