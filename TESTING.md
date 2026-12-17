# 검증 기록과 재현 절차

## 실제 실행 결과

| 항목 | 결과 | 확인 범위 |
|---|---|---|
| Java 및 Wrapper | 통과 | Temurin 17.0.21.1, Gradle 8.8. 배포 파일과 Wrapper JAR의 SHA-256 대조 |
| `./test-core.sh` 및 Gradle duelTest | 통과 | 5개 그룹, 78개 검사. 동일한 테스트를 두 경로에서 실행 |
| `./gradlew clean build` | 통과 | ForgeGradle 6.0.36, 47.3.0 컴파일 및 reobfJar. 최종 수정 후 오프라인 clean build도 통과 |
| `python3 verify.py build/libs/sunrise_duel-1.0.0.jar` | 통과 | README·AI 링크, 설정, Java 17 클래스, CRC, 메타데이터, Mixin 등록과 SRG 표식 |
| 개발 서버 | 통과 | `./gradlew --offline runServer -x downloadAssets`, Done 확인, 콘솔 설정 리로드 및 stop 정상 종료 |
| 기본 전용 서버 | 통과 | Forge 47.3.0, SUNRISE Duel만 설치, Java Edition 1.20.1 프로토콜 클라이언트 4개 |
| 선택 모드 서버 | 부분 검증 | Forge 47.4.4와 선택 모드 8개 기동. 서버 내부 시험 플레이어 3명으로 혼합 파티 및 피해·구조 판정 확인 |
| 실제 그래픽 클라이언트 및 운영 무기 | 미실행 | 운영 파일 목록과 같은 버전의 클라이언트·무기 애드온 구성이 제공되지 않음 |

## 전용 서버에서 관찰한 결과

기본 서버는 루프백 주소의 격리된 오프라인 테스트 서버입니다. minecraft-protocol 1.68.0으로 모드 없는 연결 4개를 만들고 공격 패킷, 명령어, 체력·속도·채팅을 확인했습니다. 온라인 계정 인증과 화면 입력은 시험하지 않았습니다. 클라우드에서 Mojang 공개키 및 버전 조회가 실패했으나 로컬 검증은 진행됐습니다. 운영 서버에서 인증을 끄지 마세요. 클라이언트 리소스 서버의 403은 전용 서버 실행 시 downloadAssets 작업을 제외해 해결했습니다.

- 기본 보호와 5초 카운트다운 중에는 타격 후 체력 20 유지. A–B, C–D의 시작 후 각 상대는 맨손 공격에 20에서 19로 감소했고 교차 공격은 차단됐습니다. 일반 사용자의 관리 명령은 거부됐습니다. 잘못된 adminLevel=0 리로드 후 기존 0초 카운트다운이 유지됐습니다.
- 바닐라 철검 휩쓸기는 상대와 허스크에만 피해를 줬습니다. 제3자는 체력 20과 위치를 유지했고 넉백 패킷이 없었습니다. 소유자를 지정한 투척 독 물약은 상대만 중독시켰고 제3자는 영향을 받지 않았습니다. 시전자 자신의 피해는 보호 대상이 아닙니다.
- 소환한 화살의 소유자를 A로 지정해 같은 궤적에서 비교했습니다. 발사 후 기권하면 B를 통과해 체력 20 유지, 활성 결투에서는 16으로 감소했습니다. 로그아웃과 네더 이동은 승패 없이 취소됐고 결투 도중 서버 종료 후 재접속하면 양쪽 모두 기본 보호 상태였습니다.
- 서버의 damage 명령으로 상대·낙하·허스크 피해를 각각 발생시켜 실제 사망과 결과를 확인했습니다. 토템 발동 후 결투 유지, 사망 후 keepInventory=true에서 에메랄드 3개와 경험치 7레벨 유지, 기존 팀원 2명 유지를 확인했습니다. 자연 낙하·용암과 keepInventory=false 대조 실험은 남아 있습니다.
- 활성 결투도 pvp=false 또는 동일 팀 friendlyFire=false에서 피해가 차단됐습니다. 두 조건을 허용하면 피해가 적용됐습니다.
- Better Combat 보완 후 최종 JAR로 기본 서버를 다시 시작해 4인 접속, 보호, 동시 결투, 상대·낙하 사망과 결과를 재확인했습니다. 앞의 개별 시험은 개발 중 같은 1.0.0 후보로 수행했습니다.

## 선택 모드 실행 결과

[재현 코드 및 절차](./integration/README.md) · [관찰 로그](./integration/observed.txt) · [시험 파일 SHA-256](./integration/mods.sha256)

선택 모드 서버에서는 Party HUD, PlayerRevive, CreativeCore, Epic Fight 채널이 바닐라 클라이언트를 거절했습니다. 그래서 서버 내부의 ServerPlayer와 각 모드 API로 다음 항목을 확인했습니다. 이 결과는 모든 모드를 설치한 실제 클라이언트의 접속이나 화면 동작까지 보장하지 않습니다.

- Epic Fight 모드의 A와 일반 모드의 B, Epic Fight 모드의 C를 같은 3인 Party HUD 파티에 두었습니다. A의 EpicFightDamageSource 공격에 B만 체력이 20에서 17로 감소하고 경직·이동이 발생했습니다. C는 체력 20, 경직 없음, 속도 0이었습니다. A를 일반 모드로 전환하고 최종 사망까지 파티 인원은 3명으로 유지됐습니다.
- Better Combat 서버의 다중 공격 처리기에 철검으로 B와 C를 전달했습니다. allow_fast_attacks=true에서 수정 전 C의 무적 시간이 즉시 8→0으로 감소했습니다. 보완 후 B 체력 14→13.818, C 체력 20 유지, C 무적 시간은 직후 8, 5틱 후 3이었습니다.
- 차단된 공격 직후 In Combat 상태는 세 명 모두 false였습니다. 허용된 피해 직후에는 피격자 B만 true였습니다. 공격자 태그와 실제 블록 설치 제한은 클라이언트 입력으로 추가 검증하세요. C가 적용한 독은 거절되고 재생은 허용됐습니다.
- PlayerRevive에서 쓰러짐(체력 10)과 서버 revive 호출 후(체력 2) 결투 유지, 재차 쓰러진 뒤 서버 kill 호출로 출혈사 처리 시 체력 0과 참가자당 한 번의 승패 알림을 확인했습니다. 실제 구조 키 유지·출혈 타이머 만료는 미확인입니다.
- Better Combat × Epic Fight Compat, 무기 애드온, 실제 스킬 연타와 전환 중 패킷 타이밍은 아직 검증하지 않았습니다.

규칙 테스트는 UUID 4개의 16가지 조합, 평상시·대기·시작 경계, 제3자, 두 결투의 독립성, 수신자 위조, 교차 신청, 중복 수락, 거절, 만료·재신청 후 구 버튼, 취소, 기권, 관리 중단, 재신청 대기, 참가 조건 변화, 사망 결과 중복 방지, 설정 오류를 검사합니다. 로그아웃·차원 이동은 해당 취소 함수를 호출하고 재시작은 상태 객체를 재생성합니다. 늦은 타격은 종료 직후 같은 UUID로 다시 판정합니다. 이 테스트는 실제 네트워크 패킷, 화살, Forge 이벤트 연결이나 모드의 런타임 동작을 검증하지 않습니다.

## 명세 검토와 설계 근거

[Forge 1.20.1 RB3 소스](https://github.com/MinecraftForge/MinecraftForge/tree/e1f057278d7f527cb9b440f11c735e6ef5d02038)와 [MCPConfig 1.20.1](https://github.com/MinecraftForge/MCPConfig/tree/master/versions/release/1.20.1)을 대조했습니다. 아래 흐름은 패치 및 API 검토 기준입니다. 전용 서버에서 확인한 항목은 위 결과를 참고하세요.

1. 전역 PvP 및 팀 아군 공격 규칙은 개별 결투 한 쌍을 표현하지 못합니다. 바닐라 ServerPlayer.hurt의 PvP·canHarmPlayer 검사에서 거절하면 Player.hurt의 Forge 훅까지 가지 못합니다. 근접 공격의 AttackEntityEvent는 이보다 앞서 발생할 수 있습니다. 기존 파티·팀의 추가 거절도 강제로 덮어쓰지 않습니다.
2. Player.attack 진입 시 AttackEntityEvent, AbstractArrow 충돌 시 ProjectileImpactEvent(SKIP_ENTITY), 폭발 대상 목록이 정해질 때 ExplosionEvent.Detonate를 처리합니다. Player.hurt의 ForgeHooks.onPlayerAttack이 LivingAttackEvent를 호출하고 실제 체력 계산 단계에서 LivingHurtEvent가 발생합니다. 두 단계 모두 HIGHEST에서 검사합니다. 피해량만 0으로 바꾸는 방식은 앞선 부작용을 막지 못합니다.
3. 기본 서버용 Mixin 세 개는 Minecraft 1.20.1 공식 이름과 SRG 이름을 병기합니다. Gradle 빌드에서 별도 refmap 생성 없이 동작하도록 설계했습니다. 원본 JAR은 수정하지 않습니다.
   - ServerPlayer.die(m_6667_)의 TAIL만 처리합니다. 토템으로 살면 사망 처리로 진입하지 않고, ForgeHooks.onLivingDeath로 취소되면 초반에 반환합니다. LOWEST 이벤트에서 즉시 확정하면 이후 같은 우선순위의 취소를 놓칠 수 있습니다. 사후 틱까지 기다리면 후속 로그아웃과 순서가 뒤바뀔 수 있습니다.
   - LivingEntity.addEffect(m_147207_)의 출처 인자가 있는 오버로드에서 해로운 효과만 거절합니다. MobEffectEvent.Applicable에는 출처가 없고 Added는 취소할 수 없습니다. 직접 체력을 바꾸거나 출처 없는 효과는 여전히 예외입니다.
   - Player.attack(m_5706_) 내부의 LivingEntity.knockback(m_147240_) 호출을 검사합니다. 바닐라 휩쓸기는 hurt 전 넉백을 호출하고 LivingKnockBackEvent에는 공격자가 없습니다. 다른 모드가 같은 호출을 대체할 경우 충돌할 수 있습니다. 기동 로그에서 Redirect 충돌과 주입 개수를 확인하세요.
   - 선택 연동 BetterCombatMixin은 1.9.0의 ServerNetwork 다중 공격 처리에서 LivingEntity.invulnerableTime(f_19802_)을 쓰는 지점만 가로챕니다. Forge 이벤트보다 앞선 동작이라 공격 취소만으로 보호되지 않습니다. @Pseudo로 모드가 없으면 건너뛰고 정확한 메서드 서명이 없는 버전에는 강제 주입하지 않습니다. 대안인 allow_fast_attacks=false는 전체 전투 속도에 영향을 주므로 자동 변경하지 않습니다.
4. [PlayerRevive](https://github.com/CreativeMD/PlayerRevive/blob/86d09e722287a4cb5b7655c902dabd8eebc6959f/src/main/java/team/creative/playerrevive/server/ReviveEventServer.java)의 playerDied는 쓰러짐 진입 시 사망 이벤트를 취소하고 체력을 복구합니다. 구조 허용자, 쓰러진 상태의 신규 신청·기권 제한은 운영 검토 사항입니다. 생존 여부만으로 모든 쓰러짐 상태를 구분할 수 없습니다.
5. [Epic Fight](https://github.com/Antikythera-Studios/epicfight/blob/4db34de1f04ad193b33478c7a959226cabae27b2/src/main/java/yesman/epicfight/events/EntityEvents.java)의 hurtEvent는 경직을 적용합니다. 기본 우선순위보다 앞서 취소하지만 별도 공격 패킷·애니메이션은 확인이 필요합니다. [Better Combat](https://github.com/ZsoltMolnarrr/BetterCombat/blob/8814f0297bb85f4513646e73d604069487ce7322/common/src/main/java/net/bettercombat/network/ServerNetwork.java)은 대상마다 공격하며 설정에 따라 공격 전에 무적 시간이나 넉백 배율을 조정합니다. 피해 취소만으로 선행 변경 복원을 보장할 수 없습니다.

## 재현 및 운영 전 통과 기준

1. Java 17에서 README 빌드 명령을 실행합니다. Forge Maven, Mojang 버전 메타데이터·게임 다운로드, Minecraft 라이브러리 저장소 접근을 확인합니다. 빌드 후 `python3 verify.py build/libs/sunrise_duel-1.0.0.jar`로 클래스, 메타데이터, Mixin 등록과 SRG 변환을 확인합니다. 개발 서버는 `./gradlew runServer -x downloadAssets`로 실행합니다. EULA는 서버 운영자가 직접 확인하고 동의한 경우에만 진행합니다.
2. 배포 검사는 깨끗한 1.20.1 Forge 47.3.0 전용 서버에 빌드된 JAR만 넣고 실행합니다. 서버 로그의 Done, Mixin 오류 부재를 확인합니다. SUNRISE Duel 없는 클라이언트 A~D로 접속하고 /duel status를 확인합니다. 비관리자의 admin 명령 거절, 콘솔 중단 및 파일 오류 리로드도 확인합니다.
3. pvp=false, pvp=true와 동일 팀 friendlyFire=false, 두 값 모두 true인 경우를 순서대로 비교합니다. 설정 변경 시 재시작합니다. 마지막 경우에만 같은 팀의 활성 결투에서 정상 타격이 가능해야 합니다. 임시 테스트 팀만 사용합니다.
4. 평상시, A→B 신청, 카운트다운, 시작 후를 비교합니다. C→A 화살, A→C 공격, A의 휩쓸기 범위에 B·C·좀비를 넣고 체력, 이동 거리, 화염, 독, 경직과 전투 표시를 기록합니다. 시작 후 B와 좀비만 맞아야 합니다. C↔D도 시작하고 두 결투 간 양방향 차단을 확인합니다. 투척 회복과 해로운 물약, 길들인 늑대, TNT, 관통 화살도 반복합니다.
5. 먼 거리에서 A가 B에게 화살을 쏜 직후 기권합니다. 도착 시 피해가 없어야 합니다. 신청·카운트다운·활성 단계마다 로그아웃, 차원 이동, 서버 재시작을 반복해 재접속 시 권한이 없는지 확인합니다. 수락 전·시작 직전 관전 전환도 시험합니다.
6. 새 결투마다 상대 공격, 낙하·용암, 몬스터로 각각 실제 사망시킵니다. 양쪽에 결과가 한 번씩만 표시되고 리스폰·차원 이동 후에도 그대로여야 합니다. 토템 사용, 사망 이벤트 취소, PlayerRevive 쓰러짐→구조는 결투를 유지하고 출혈사·최종 사망만 종료해야 합니다. 같은 틱 양쪽 사망도 확인합니다. 아이템·경험치, 몬스터 피해와 파티 구성이 모드 미설치 대조군과 같은지 비교합니다.
7. 기본 Forge → Better Combat → Epic Fight → Better Combat × Epic Fight Compat와 혼합 파티 → PlayerRevive 및 선행 모드 → Epic RPG: In Combat·Party HUD 순으로 조합별 파일명·해시·설정을 기록하고 4~6을 반복합니다. 일반 전투↔Epic Fight 전환 직전·직후의 중복 타격, 무적 시간, 경직, 차단된 공격 후 블록 설치와 파티 HUD를 확인합니다. 같은 우선순위 또는 취소 이벤트를 수신하는 모드는 별도 관찰합니다.
8. 실제 채택 시 P1nero's Epic X Cataclysm, WOM, Invincible, Nightfall과 Cataclysm 무기의 패링·회복·광역 스킬을 검사합니다. Nightfall 자체 무기 잠금은 서버 정책을 유지합니다. Weapons of Legendary Monsters는 검토 후보, Celestisynth는 제외 방향이므로 확정 설치 목록으로 취급하지 않습니다. 문제가 생기면 최초로 실패한 조합과 직전 성공 조합의 로그·설정 차이를 확보합니다.
