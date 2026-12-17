package dev.sunrise.duel;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Properties;
import java.util.Set;

record Rules(int requestSeconds, int countdownSeconds, int cooldownSeconds,
             Notification notification, boolean buttons, int adminLevel) {
    enum Notification { CHAT, ACTIONBAR, BOTH }
    static final Rules DEFAULT = new Rules(30, 5, 10, Notification.BOTH, true, 2);

    static Rules read(Path file) throws IOException {
        if (Files.notExists(file)) {
            Files.writeString(file, """
                    requestSeconds=30
                    countdownSeconds=5
                    cooldownSeconds=10
                    notification=BOTH
                    buttons=true
                    adminLevel=2
                    """, StandardOpenOption.CREATE_NEW);
        }
        Properties values = new Properties();
        try (Reader reader = Files.newBufferedReader(file)) {
            values.load(reader);
        }
        if (!values.keySet().equals(Set.of("requestSeconds", "countdownSeconds", "cooldownSeconds",
                "notification", "buttons", "adminLevel"))) {
            throw new IllegalArgumentException("설정 키 누락 또는 오타");
        }
        String buttons = values.getProperty("buttons");
        if (!buttons.equals("true") && !buttons.equals("false")) throw new IllegalArgumentException("buttons");
        return new Rules(number(values, "requestSeconds", 1, 600),
                number(values, "countdownSeconds", 0, 60),
                number(values, "cooldownSeconds", 0, 3600),
                Notification.valueOf(values.getProperty("notification")),
                Boolean.parseBoolean(buttons), number(values, "adminLevel", 1, 4));
    }

    private static int number(Properties values, String key, int min, int max) {
        int n = Integer.parseInt(values.getProperty(key));
        if (n < min || n > max) throw new IllegalArgumentException(key);
        return n;
    }
}
