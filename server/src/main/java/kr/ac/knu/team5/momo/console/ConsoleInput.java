package kr.ac.knu.team5.momo.console;

import java.io.Console;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.NoSuchElementException;
import java.util.Scanner;

final class ConsoleInput {
    private final Console console = System.console();
    private final Scanner scanner = console == null ? new Scanner(System.in, StandardCharsets.UTF_8) : null;

    String line(String prompt) {
        String value;
        if (console != null) {
            value = console.readLine("%s", prompt);
        } else {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) throw new NoSuchElementException("입력이 종료되었습니다.");
            value = scanner.nextLine();
        }
        if (value == null) throw new NoSuchElementException("입력이 종료되었습니다.");
        return value.trim();
    }

    String text(String prompt, int max) {
        while (true) {
            String value = line(prompt);
            if (!value.isEmpty() && value.codePointCount(0, value.length()) <= max) return value;
            System.out.println("1~" + max + "자 사이로 입력하세요.");
        }
    }

    int number(String prompt, int min, int max) {
        while (true) {
            try {
                int value = Integer.parseInt(line(prompt));
                if (value >= min && value <= max) return value;
            } catch (NumberFormatException ignored) { }
            System.out.println(min + "~" + max + " 사이의 정수를 입력하세요.");
        }
    }

    String date(String prompt) {
        while (true) {
            String value = line(prompt);
            try {
                if (value.matches("\\d{4}-\\d{2}-\\d{2}")) {
                    LocalDate.parse(value);
                    return value;
                }
            } catch (DateTimeParseException ignored) { }
            System.out.println("실제 날짜를 YYYY-MM-DD 형식으로 입력하세요.");
        }
    }

    char[] password(String prompt) {
        if (console != null) {
            char[] value = console.readPassword("%s", prompt);
            if (value == null) throw new NoSuchElementException("입력이 종료되었습니다.");
            return value;
        }
        return line(prompt + "(현재 입력 환경에서는 화면에 표시됨) ").toCharArray();
    }

    boolean confirm(String prompt) {
        return "y".equalsIgnoreCase(line(prompt + " [y/N]: "));
    }
}
