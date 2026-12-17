# SUNRISE Duel

[![AI 사용 내역](https://img.shields.io/badge/AI-assisted-2563EB)](./AI_USAGE.md)

이 프로젝트는 개발 과정에서 AI 도구를 사용했습니다. [사용 범위와 검증 내역](./AI_USAGE.md)

Minecraft 1.20.1 전용 서버에서 평소 PvP를 막고, 양쪽이 동의한 1대1 결투가 시작되면 두 참가자 사이에서만 허용합니다. 클라이언트용 SUNRISE Duel이나 외부 AI 연결은 필요 없습니다.

**개발 상태** — Java 17 빌드와 규칙 검사 78개 통과. 전용 서버에서 모드 없는 클라이언트 4개의 동시 결투와 선택 모드의 서버 동작을 확인했습니다. [검증 기록과 재현 절차](./TESTING.md)

## 실행 기반과 호환 대상

필수 실행 환경은 Minecraft 1.20.1 전용 서버, Java 17, Forge입니다. 아래 선택 모드는 SUNRISE Duel의 필수 의존성이 아닙니다. 아래는 테스트 버전입니다. 실제 운영 서버의 버전은 미확인입니다. 선택 모드 조합은 서버에서 시험했으며 그래픽 클라이언트의 조작·표시 검증은 남아 있습니다.

| 구분 | 프로젝트 | 배포처 | 버전 | 설치 위치 | 확인 상태 |
|---|---|---|---|---|---|
| 필수 | [Minecraft Forge](https://github.com/MinecraftForge/MinecraftForge) | [Forge](https://files.minecraftforge.net/) | 47.3.0 / 47.4.4 | 서버 런타임 | 단독 / 혼합 설치 기동 |
| 선택 | [Epic Fight](https://github.com/Antikythera-Studios/epicfight) | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/epic-fight-mod) | 20.15.4 | 서버·클라이언트 | 모드 전환, 피해·경직 판정 |
| 선택 | [Better Combat](https://github.com/ZsoltMolnarrr/BetterCombat) | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/better-combat-by-daedelus) | 1.9.0 | 서버·클라이언트 | 다중 공격·무적 시간 |
| 선택 | [PlayerRevive](https://github.com/CreativeMD/PlayerRevive) | [Modrinth](https://modrinth.com/mod/playerrevive) | 2.0.31 | 서버·클라이언트 | 쓰러짐·구조·출혈사 |
| 선택 | Epic RPG: In Combat (소스 미확인) | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/epic-rpg-incombat) | 1.0.5 | 서버·클라이언트 | 차단된 공격 후 전투 상태 확인 |
| 선택 | Epic RPG: Party HUD (소스 미확인) | [Modrinth](https://modrinth.com/mod/party-hud) | 2.0.8 | 서버·클라이언트 | 3인 파티 유지, HUD 미확인 |
| 선택 모드 선행 | [CreativeCore](https://github.com/CreativeMD/CreativeCore) | [Modrinth](https://modrinth.com/mod/creativecore) | 2.12.42 | 서버·클라이언트 | PlayerRevive와 기동 |
| 선택 모드 선행 | [playerAnimator](https://github.com/KosmX/fabricPlayerAnimation) | [Modrinth](https://modrinth.com/mod/playeranimator) | 1.0.2-rc1 | 서버·클라이언트 | Better Combat과 기동 |
| 선택 모드 선행 | [Cloth Config API](https://github.com/shedaniel/ClothConfig) | [Modrinth](https://modrinth.com/mod/cloth-config) | 11.1.165 | 양쪽 권장 | Better Combat과 기동 |
| 연동 후보 | [P1nero's Epic X Cataclysm](https://github.com/P1neapplell0/P1nero-s-Epic-Cataclysm) | 미확인 | 미확인 | 미확인 | 미검증 |
| 연동 후보 | Epic Fight Nightfall (소스 미확인) | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/epicfight-nightfall) | 미확인 | 미확인 | 미검증 |

선택 모드의 선행 라이브러리와 설치 위치는 해당 파일의 배포 안내를 따르세요. [SUNRISE 기획서와 TODO](https://github.com/F-iS-ma/SUNRISE/tree/e1e3772966b44e41c9786bbe923e3cd3b1b23e86)에는 채택 후보도 포함됩니다.

## 빌드와 설치

JDK 17로 JAVA_HOME과 PATH를 설정하고 저장소 루트에서 실행합니다. Windows에서는 gradlew.bat을 사용하세요.

```sh
java -version
./test-core.sh
./gradlew clean build
python3 verify.py build/libs/sunrise_duel-1.0.0.jar
```

마지막 검사는 Python 3.11 이상을 사용합니다. GitHub Actions에서 수동으로 실행할 수 있는 Forge build 워크플로도 포함합니다. 개발 서버는 `./gradlew runServer -x downloadAssets`로 실행합니다. 전용 서버에 필요 없는 클라이언트 리소스 다운로드를 생략합니다. EULA 동의는 운영자가 확인하세요. 빌드가 성공하면 재매핑된 JAR 하나만 테스트 서버의 `mods/`에 넣으세요. 원본 서버 JAR이나 선택 모드를 수정하지 마세요.

1. 테스트 월드를 백업하고 Forge 47.3.0 서버를 준비합니다. 모드 메타데이터는 47.3.0 이상 47.x를 허용합니다. **Epic Fight 20.15.4는 Forge 47.4.0 이상을 요구합니다.** 이 조합에서는 47.4.4를 사용했습니다.
2. 서버를 끄고 `server.properties`에 `pvp=true`를 지정합니다. 같은 점수판 팀끼리 결투할 경우 해당 팀의 `friendlyFire`도 true여야 합니다. 이 값은 다른 팀원에게도 영향을 주므로 운영자와 먼저 확인하세요.
3. 서버를 시작하고 로그에서 Mixin 오류와 설정 경고를 확인합니다. [검증 절차](./TESTING.md)로 보호가 실제 작동하기 전에는 공개하지 마세요. 모드를 제거할 때는 먼저 서버를 끄고 기존 PvP 정책을 복원하세요.
4. 기본 Forge에서 정상 동작한 뒤 선택 모드를 한 조합씩 추가합니다. 공격이 전혀 안 되면 PvP·팀·파티 보호를, 피해 없이 경직이 남으면 공격 모드의 이벤트 순서와 Mixin 충돌을 먼저 확인하세요. 모드가 적용되지 않았다면 운영 서버를 열지 마세요.

## 명령어

| 명령 | 동작 |
|---|---|
| `/duel request <player>` | 같은 차원의 온라인 생존 플레이어에게 신청 |
| `/duel accept <player>` | 신청자를 지정해 현재 요청 수락 |
| `/duel deny <player>` | 신청자를 지정해 거절 |
| `/duel cancel` | 신청 또는 카운트다운 취소 |
| `/duel surrender` | 진행 중 기권, 상대 승리 |
| `/duel status` | 상대와 현재 단계, 대기 중 남은 시간 확인 |
| `/duel admin stop <player>` | 운영자가 승패 없이 중단 |
| `/duel admin reload` | 운영자가 설정 파일 전체를 다시 읽음 |

예를 들어 Alice가 `/duel request Bob`을 보내면 Bob이 채팅의 **[수락]** 또는 **[거절]**을 누릅니다. 직접 `/duel accept Alice`도 가능합니다. 버튼에는 요청별 무작위 UUID가 들어가며 수신자와 요청을 모두 확인합니다. 이전 신청의 버튼은 새 신청에 사용할 수 없습니다.

자기 자신, 사망자, 관전자, 타 차원 상대, 중복 참여는 허용하지 않습니다. 먼저 접수된 신청이 두 자리를 예약하므로 교차 신청도 거절합니다. 시작 신호 전에는 피해를 차단합니다. 시작 후에는 실제 사망 원인이 상대·몬스터·환경 중 무엇이든 생존 상대가 승리합니다. 같은 틱에는 서버가 먼저 사망 처리를 완료한 쪽이 패배합니다. 첫 확정 시 즉시 양쪽 상태를 제거해 중복 결과와 추가 피해를 방지하려는 기본 정책입니다.

쓰러짐, 구조, 토템 발동만으로 패배시키지 않습니다. 구조 가능 대상은 PlayerRevive 정책에 맡깁니다. 로그아웃·차원 이동은 남아 있는 결투만 취소합니다. 재시작 시 권한은 소멸합니다. 아이템·경험치 유지, 장비, 회복, 전리품, 보상, 파티, 점수판 팀은 변경하지 않습니다.

## 설정

서버 루트의 [config/sunrise_duel.properties](./config/sunrise_duel.properties)가 없으면 시작 시 생성합니다. 아래 여섯 키를 모두 유지하세요.

```properties
requestSeconds=30
countdownSeconds=5
cooldownSeconds=10
notification=BOTH
buttons=true
adminLevel=2
```

| 키 | 범위와 적용 시점 |
|---|---|
| requestSeconds | 1~600초, 새 신청의 만료 시간 |
| countdownSeconds | 0~60초, 수락 시 결정. 0은 즉시 시작 |
| cooldownSeconds | 0~3600초, 신청 성공 순간부터 신청자에게 적용. 거절·취소 후에도 남은 시간 유지 |
| notification | CHAT, ACTIONBAR, BOTH 중 하나. 다음 알림부터 적용. 신청·상태·오류는 채팅 유지 |
| buttons | true 또는 false. 새 신청에 클릭 버튼 표시 여부. 명령어는 항상 가능 |
| adminLevel | 정수 1~4, 다음 관리 명령 실행에 필요한 최소 권한 |

시간은 서버 20틱당 1초입니다. 리로드 오류 시 마지막 정상값을 유지하고 첫 시작 오류 시 기본값을 사용합니다. 적용 중인 타이머는 변경하지 않습니다.

## 보호 범위

공격자와 피해자의 UUID로 타격 시점에 판정합니다. 투사체·소유자·폭발·영역 효과·소환물의 출처를 최대 8단계 추적합니다. 늦게 도착한 화살도 현재 규칙을 따릅니다. 남은 스킬과 투사체를 따로 제거하지 않습니다. 보호된 플레이어를 통과하는 화살은 뒤의 몬스터 등에 맞을 수 있습니다.

출처가 사라진 투사체, 소유자를 노출하지 않는 소환물, 직접 체력·위치를 바꾸는 스킬, 별도 전투 태그와 경직은 차단을 보장할 수 없습니다. 공격자 없는 피해를 일괄 차단하면 환경·몬스터 전투도 막히므로 그대로 둡니다. 지속 효과는 출처가 있는 해로운 효과의 새 적용만 검사합니다. 기존 효과를 지우지 않습니다. [이벤트 순서와 Mixin 선택 근거](./TESTING.md)를 참고하세요.

Better Combat 1.9.0의 빠른 공격이 제3자의 무적 시간을 지우지 않도록 해당 버전의 공격 처리만 보완합니다. 다른 버전으로 변경할 때는 무적 시간을 다시 확인하세요. Better Combat이 없으면 Mixin이 선택 대상을 찾지 못했다는 경고를 남기고 해당 연동을 건너뛸 수 있습니다. 기동 실패나 다른 Mixin 주입 오류가 있으면 로그를 따로 조사하세요.

## 릴리스 노트 예시

SUNRISE Duel 1.0.0 후보 — 상호 동의 결투, 기본 PvP 보호, 서버 관리자 명령을 추가했습니다. [AI 사용 내역](./AI_USAGE.md) · [검증 범위](./TESTING.md)
