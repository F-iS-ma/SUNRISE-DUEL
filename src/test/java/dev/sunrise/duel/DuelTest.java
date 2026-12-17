package dev.sunrise.duel;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class DuelTest implements Arena.Players {
    private static final UUID A = new UUID(0, 1), B = new UUID(0, 2), C = new UUID(0, 3), D = new UUID(0, 4);
    private static final Rules FAST = new Rules(1, 1, 0, Rules.Notification.CHAT, true, 2);
    private final List<String> notices = new ArrayList<>();
    private final Set<UUID> ineligible = new HashSet<>();
    private final Set<UUID> moved = new HashSet<>();
    private Arena arena = new Arena(this, FAST);
    private UUID token;
    private static int checks;

    public String name(UUID id) { return "" + id.getLeastSignificantBits(); }
    public boolean eligible(UUID id) { return !ineligible.contains(id); }
    public boolean sameDimension(UUID a, UUID b) { return moved.contains(a) == moved.contains(b); }
    public void notify(UUID id, String message) { notices.add(name(id) + message); }
    public void invite(UUID id, UUID from, UUID request) { token = request; }

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("check " + (checks + 1));
        checks++;
    }

    private static void reject(Runnable action) {
        try { action.run(); }
        catch (IllegalArgumentException expected) { checks++; return; }
        throw new AssertionError("Expected rejection");
    }

    private void ticks(int count) { for (int i = 0; i < count; i++) arena.advance(); }

    private void prepare(UUID from, UUID to) {
        arena.request(from, to);
        arena.answer(to, from, token, true);
    }

    private void pairs() {
        check(!arena.blocks(null, B) && !arena.blocks(A, null) && !arena.blocks(A, A));
        check(arena.blocks(A, B) && arena.blocks(B, A));
        arena.request(A, B);
        check(arena.blocks(A, B));
        reject(() -> arena.request(B, A));
        reject(() -> arena.request(A, C));
        reject(() -> arena.request(C, B));
        reject(() -> arena.answer(C, A, token, true));
        reject(() -> arena.answer(A, B, token, true));
        arena.answer(B, A, token, true);
        reject(() -> arena.answer(B, A, token, true));
        reject(() -> arena.surrender(B));
        prepare(C, D);
        ticks(19);
        check(arena.blocks(A, B) && arena.blocks(C, D));
        ticks(1);
        for (UUID x : List.of(A, B, C, D)) for (UUID y : List.of(A, B, C, D)) {
            check(arena.blocks(x, y) == (List.of(A, B).contains(x) != List.of(A, B).contains(y)));
        }
        reject(() -> arena.cancel(A));
        arena.surrender(B);
        check(arena.blocks(A, B) && arena.blocks(B, A)); // also the decision for a late hit
        check(!arena.blocks(C, D) && arena.blocks(C, A));
        check(notices.get(notices.size() - 1).contains("1 님 승리"));
        arena = new Arena(this, FAST);
        check(arena.blocks(C, D));
    }

    private void invitations() {
        reject(() -> arena.request(A, A));
        arena.request(A, B);
        UUID old = token;
        ticks(20);
        reject(() -> arena.answer(B, A, old, true));
        arena.request(A, B);
        reject(() -> arena.answer(B, A, old, true));
        reject(() -> arena.answer(B, A, old, false));
        arena.answer(B, A, null, false);
        check(arena.blocks(A, B));
        prepare(A, B);
        arena.cancel(B);
        ticks(20);
        check(arena.blocks(A, B));
        arena.configure(new Rules(1, 0, 2, Rules.Notification.BOTH, false, 4));
        prepare(A, B);
        check(!arena.blocks(A, B));
        arena.stop(A, "관리자");
        reject(() -> arena.request(A, B));
        ticks(40);
        arena.request(A, B);
        arena.cancel(A);
        check(arena.blocks(A, B));
    }

    private void conditions() {
        for (Set<UUID> invalid : List.of(moved, ineligible)) {
            for (UUID who : List.of(A, B)) {
                invalid.add(who);
                reject(() -> arena.request(A, B));
                invalid.clear();
                arena.request(A, B);
                invalid.add(who);
                arena.answer(B, A, null, true);
                invalid.clear();
                ticks(20);
                check(arena.blocks(A, B));
                prepare(A, B);
                ticks(19);
                invalid.add(who);
                ticks(1);
                invalid.clear();
                check(arena.blocks(A, B));
            }
        }
    }

    private void outcomes() {
        for (String reason : List.of("접속 종료", "차원 이동", "관리자 중단")) {
            prepare(A, B);
            ticks(20);
            check(arena.stop(B, reason));
            check(arena.blocks(B, A));
            check(!notices.get(notices.size() - 1).contains("승리"));
        }
        arena.request(A, B);
        arena.died(A);
        check(arena.blocks(A, B));
        prepare(A, B);
        ticks(20);
        int before = notices.size();
        arena.died(A);
        arena.died(B);
        arena.died(A);
        check(!arena.stop(A, "차원 이동"));
        check(!arena.stop(B, "접속 종료"));
        check(notices.size() == before + 2 && notices.get(before).contains("2 님 승리"));
        check(arena.blocks(A, B));
    }

    private void configuration() throws Exception {
        Path dir = Files.createTempDirectory("sunrise-config");
        Path file = dir.resolve("test.properties");
        try {
            check(Rules.read(file).equals(Rules.DEFAULT));
            check(Rules.read(Path.of("config/sunrise_duel.properties")).equals(Rules.DEFAULT));
            String base = Files.readString(file);
            for (String bad : List.of("requestSeconds=0", "countdownSeconds=61", "buttons=yes",
                    "cooldownSeconds=3601", "notification=ALL", "adminLevel=0", "typo=true", "adminLevel=x")) {
                Files.writeString(file, base + bad + "\n");
                try {
                    arena.configure(Rules.read(file));
                    throw new AssertionError(bad);
                } catch (IllegalArgumentException expected) { checks++; }
            }
            prepare(A, B);
            ticks(20);
            check(!arena.blocks(A, B)); // previous 1s countdown survived invalid reloads
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        }
    }

    public static void main(String[] args) throws Exception {
        new DuelTest().pairs();
        new DuelTest().invitations();
        new DuelTest().conditions();
        new DuelTest().outcomes();
        new DuelTest().configuration();
        System.out.println("PASS: 5 groups, " + checks + " assertions");
    }
}
