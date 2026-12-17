package dev.sunrise.duel;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

/** Confined to the server thread. Both participant keys always refer to the same match. */
final class Arena {
    interface Players {
        String name(UUID id);
        boolean eligible(UUID id);
        boolean sameDimension(UUID a, UUID b);
        void notify(UUID id, String message);
        void invite(UUID recipient, UUID sender, UUID token);
    }

    private enum Phase { PENDING, COUNTDOWN, ACTIVE }
    private static final class Match {
        final UUID sender, recipient;
        final UUID token = UUID.randomUUID();
        Phase phase = Phase.PENDING;
        long deadline;
        Match(UUID sender, UUID recipient, long deadline) {
            this.sender = sender;
            this.recipient = recipient;
            this.deadline = deadline;
        }
        UUID other(UUID id) { return sender.equals(id) ? recipient : sender; }
    }

    private final Players players;
    private final Map<UUID, Match> matches = new HashMap<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private long tick;
    private Rules rules;

    Arena(Players players, Rules rules) {
        this.players = players;
        this.rules = rules;
    }

    void configure(Rules rules) { this.rules = rules; }

    boolean blocks(UUID attacker, UUID target) {
        if (attacker == null || target == null || attacker.equals(target)) return false;
        Match match = matches.get(target);
        return match == null || match.phase != Phase.ACTIVE || matches.get(attacker) != match;
    }

    private boolean valid(UUID a, UUID b) {
        return players.eligible(a) && players.eligible(b) && players.sameDimension(a, b);
    }

    void request(UUID from, UUID to) {
        require(!from.equals(to), "자기 자신에게 신청할 수 없습니다.");
        require(valid(from, to), "같은 차원의 생존 중인 비관전 플레이어만 가능합니다.");
        require(!matches.containsKey(from) && !matches.containsKey(to), "이미 신청 또는 결투 중입니다.");
        long remaining = cooldowns.getOrDefault(from, 0L) - tick;
        require(remaining <= 0, (remaining + 19) / 20 + "초 후 다시 신청하세요.");
        Match match = new Match(from, to, tick + 20L * rules.requestSeconds());
        matches.put(from, match);
        matches.put(to, match);
        cooldowns.put(from, tick + 20L * rules.cooldownSeconds());
        players.notify(from, players.name(to) + " 님에게 결투를 신청했습니다.");
        players.invite(to, from, match.token);
    }

    void answer(UUID recipient, UUID sender, UUID token, boolean accept) {
        Match match = matches.get(recipient);
        require(match != null && match.phase == Phase.PENDING && match.recipient.equals(recipient)
                && match.sender.equals(sender) && (token == null || match.token.equals(token))
                && tick < match.deadline, "일치하는 유효한 신청이 없습니다.");
        if (!accept) {
            finish(match, "결투 신청을 거절했습니다.");
        } else if (!valid(sender, recipient)) {
            finish(match, "참가 조건 변경으로 신청이 취소됐습니다.");
        } else {
            match.phase = Phase.COUNTDOWN;
            match.deadline = tick + 20L * rules.countdownSeconds();
            countdown(match);
        }
    }

    private void countdown(Match match) {
        long left = match.deadline - tick;
        if (!valid(match.sender, match.recipient)) {
            finish(match, "참가 조건 변경으로 결투가 취소됐습니다.");
        } else if (left <= 0) {
            match.phase = Phase.ACTIVE;
            both(match, "결투 시작! 기권은 /duel surrender");
        } else if (left % 20 == 0) {
            both(match, "결투 시작까지 " + left / 20 + "초");
        }
    }

    void advance() {
        tick++;
        if (tick % 20 == 0) cooldowns.values().removeIf(until -> until <= tick);
        for (Match match : new HashSet<>(matches.values())) {
            if (match.phase == Phase.COUNTDOWN) countdown(match);
            else if (match.phase == Phase.PENDING && tick >= match.deadline)
                finish(match, "결투 신청이 만료됐습니다.");
        }
    }

    void cancel(UUID id) {
        Match match = matches.get(id);
        require(match != null && match.phase != Phase.ACTIVE, "시작 전만 취소할 수 있습니다. 진행 중에는 /duel surrender");
        finish(match, "결투 시작 전 취소했습니다.");
    }

    void surrender(UUID id) {
        Match match = matches.get(id);
        require(match != null && match.phase == Phase.ACTIVE, "진행 중인 결투가 없습니다.");
        lose(match, id, "기권");
    }

    void died(UUID id) {
        Match match = matches.get(id);
        if (match == null) return;
        if (match.phase == Phase.ACTIVE) lose(match, id, "사망");
        else finish(match, "시작 전 사망으로 취소됐습니다.");
    }

    boolean stop(UUID id, String reason) {
        Match match = matches.get(id);
        if (match == null) return false;
        finish(match, "결투 취소 · " + reason);
        return true;
    }

    String status(UUID id) {
        Match match = matches.get(id);
        if (match == null) return "기본 PvP 보호 중입니다.";
        String state = switch (match.phase) {
            case PENDING -> match.sender.equals(id) ? "수락 대기" : "받은 신청";
            case COUNTDOWN -> "시작 대기";
            case ACTIVE -> "결투 중";
        };
        return state + " · " + players.name(match.other(id)) + (match.phase == Phase.ACTIVE
                ? "" : " · " + (match.deadline - tick + 19) / 20 + "초 남음");
    }

    private void lose(Match match, UUID loser, String cause) {
        finish(match, players.name(loser) + " 님 " + cause + " · " + players.name(match.other(loser)) + " 님 승리");
    }

    private void finish(Match match, String message) {
        matches.remove(match.sender);
        matches.remove(match.recipient);
        both(match, message);
    }

    private void both(Match match, String message) {
        players.notify(match.sender, message);
        players.notify(match.recipient, message);
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalArgumentException(message);
    }
}
