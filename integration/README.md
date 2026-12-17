# 혼합 모드 서버 시험

**테스트 전용입니다.** 이 폴더는 주 빌드에 포함되지 않습니다. localtest.jar는 자동으로 가상 플레이어를 생성하고 전투·파티·사망 처리를 수행하므로 운영 서버에 넣지 마세요.

1. 전용 테스트 디렉터리에 Java 17, Minecraft 1.20.1, Forge 47.4.4를 준비합니다. EULA에 동의한 경우에만 실행하세요. 외부에 개방하지 말고 로컬 주소로 바인딩합니다. 새로운 평지 월드에서 pvp=true로 시작합니다.
2. [테스트한 모드](../README.md)의 동일한 Forge 파일 8개를 각 배포처에서 받아 `integration/modsinfo/`에 둡니다. 이 폴더에서 `sha256sum -c ../mods.sha256`으로 확인합니다. 타사 모드 파일은 배포물에서 제외했습니다.
3. 프로젝트 루트에서 `./gradlew build`와 `./gradlew -p integration/probe build`를 별도로 실행합니다. 시험 서버의 mods 폴더에 위 8개, 주 빌드의 sunrise_duel JAR, `integration/probe/build/libs/localtest.jar`를 넣습니다.
4. [설정 예제](../config/sunrise_duel.properties)를 서버 config에 복사하고 countdownSeconds만 0으로 바꿉니다. Better Combat의 allow_fast_attacks는 true, Party HUD의 enableFtbTeamsCompat는 false로 둡니다. 서버 콘솔을 파일로 기록하고 PROBE END가 출력되면 stop으로 종료합니다. 반복할 때는 새 월드를 사용합니다.
5. [실측 기록](./observed.txt)과 비교합니다. 시험용 플레이어는 전용 서버 안에서 생성하며 외부 클라이언트와 렌더링은 사용하지 않습니다. 접속·표시 순서와 피해량은 버전 및 설정에 따라 달라질 수 있습니다. PROBE ERROR, 제3자 피해·경직·무적 시간 초기화, 구조 중 결투 종료, 중복 승리 메시지가 없어야 합니다. 승리 메시지는 참가자마다 하나씩 출력됩니다.

시험 코드는 각 모드의 서버 API를 호출합니다. 실제 키 입력과 부활 진행 바, 모드 전환 네트워크 동기화와 HUD 화면은 게임 클라이언트에서 별도로 확인해야 합니다.
