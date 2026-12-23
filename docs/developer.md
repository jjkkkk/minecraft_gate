# CharacterGate 2.12.0 · CharacterMap 1.11.0 · 개발자용 설명서

[운영자용](operator.md) · [유저용](user.md) · [상세 안내](../INSTALL.md)

## 개발 환경과 소스

JDK 25, Paper·Fabric 26.2에서 [의존성](../BUILD.md)을 준비하고 `bash build.sh all`을 실행한다. gate/는 서버, cgmap/은 클라이언트, probe/는 검증 코드다.

## 검증

설치 도구는 `python3 tests_manage.py`로 검증한다. 테스트 서버에서 보관함 전환 전후 수량과 재접속 결과를 비교하고 실제 게임에서 슬롯 클릭 위치를 확인한다.
