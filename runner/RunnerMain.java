package jt;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Точка входа образа песочницы. Компилирует решение и скрытый тест,
 * запускает тест не дольше восьми секунд и печатает один JSON-объект.
 */
public class RunnerMain {
    private static final int OUTPUT_LIMIT = 8_000;
    private static final Path SRC = Path.of("/tmp/src");
    private static final Path CLASSES = Path.of("/tmp/classes");

    public static void main(String[] args) {
        if (args.length == 1 && "--run".equals(args[0])) {
            runHiddenTest();
            return;
        }
        try {
            compileAndRun();
        } catch (Exception exception) {
            emit("fail", "Не удалось проверить решение: " + brief(exception));
        }
    }

    private static void compileAndRun() throws Exception {
        Files.createDirectories(SRC);
        Files.createDirectories(CLASSES);
        int copied = copyJava(Path.of("/work"), SRC);
        Path hidden = Path.of("/hidden/HiddenTest.java");
        if (!Files.isRegularFile(hidden)) {
            emit("fail", "Скрытый тест не найден.");
            return;
        }
        Files.copy(hidden, SRC.resolve("HiddenTest.java"), StandardCopyOption.REPLACE_EXISTING);
        if (copied == 0) {
            emit("fail", "Файл решения не найден.");
            return;
        }

        List<String> command = new ArrayList<>();
        command.add("javac");
        command.add("-encoding");
        command.add("UTF-8");
        command.add("-cp");
        command.add("/opt/sandbox");
        command.add("-d");
        command.add(CLASSES.toString());
        try (var files = Files.list(SRC)) {
            files.filter(path -> path.getFileName().toString().endsWith(".java"))
                    .map(Path::toString)
                    .forEach(command::add);
        }
        Process compiler = new ProcessBuilder(command).redirectErrorStream(true).start();
        String compilerOutput = readLimited(compiler.getInputStream());
        if (!compiler.waitFor(15, TimeUnit.SECONDS)) {
            compiler.destroyForcibly();
            emit("fail", "Компиляция заняла слишком много времени.");
            return;
        }
        if (compiler.exitValue() != 0) {
            emit("fail", "Код не компилируется:\n" + clean(compilerOutput));
            return;
        }

        Process test = new ProcessBuilder(
                "java",
                "-Dfile.encoding=UTF-8",
                "-cp",
                "/opt/sandbox:/tmp/classes",
                "jt.RunnerMain",
                "--run")
                .start();
        ByteArrayOutputStream stdout = new ByteArrayOutputStream();
        ByteArrayOutputStream stderr = new ByteArrayOutputStream();
        Thread outThread = Thread.startVirtualThread(() -> copy(test.getInputStream(), stdout));
        Thread errThread = Thread.startVirtualThread(() -> copy(test.getErrorStream(), stderr));
        boolean finished = test.waitFor(8, TimeUnit.SECONDS);
        if (!finished) {
            test.destroyForcibly();
            emit("fail", "Решение выполнялось дольше 8 секунд и было остановлено.");
            return;
        }
        outThread.join(1_000);
        errThread.join(1_000);
        String out = stdout.toString(StandardCharsets.UTF_8).trim();
        if (out.contains("{") && out.contains("}")) {
            System.out.println(out.substring(out.indexOf('{'), out.lastIndexOf('}') + 1));
            return;
        }
        String err = stderr.toString(StandardCharsets.UTF_8).trim();
        emit("fail", err.isBlank()
                ? "Проверка завершилась без результата."
                : "Во время проверки возникла ошибка:\n" + clean(err));
    }

    private static void runHiddenTest() {
        var savedOut = System.out;
        var savedErr = System.err;
        System.setOut(new java.io.PrintStream(java.io.OutputStream.nullOutputStream()));
        System.setErr(new java.io.PrintStream(java.io.OutputStream.nullOutputStream()));
        String status = "fail";
        String message = "Скрытая проверка не дошла до конца.";
        try {
            Class<?> test = Class.forName("HiddenTest");
            var main = test.getMethod("main", String[].class);
            main.invoke(null, (Object) new String[0]);
            if (Check.isOk()) {
                status = "ok";
                message = "Верно.";
            }
        } catch (Throwable thrown) {
            Throwable cause = thrown;
            if (thrown instanceof InvocationTargetException invocation && invocation.getCause() != null) {
                cause = invocation.getCause();
            }
            if (cause instanceof AssertionError) {
                message = cause.getMessage() == null ? "Решение не прошло проверку." : cause.getMessage();
            } else {
                message = "Во время проверки возникла ошибка: " + brief(cause);
            }
        } finally {
            System.setOut(savedOut);
            System.setErr(savedErr);
        }
        savedOut.println(json(status, message));
    }

    private static int copyJava(Path from, Path to) throws IOException {
        if (!Files.isDirectory(from)) {
            return 0;
        }
        int copied = 0;
        try (var files = Files.list(from)) {
            for (Path file : files.toList()) {
                String name = file.getFileName().toString();
                if (!Files.isRegularFile(file) || !name.matches("[A-Za-z_][A-Za-z0-9_]*\\.java")) {
                    continue;
                }
                Files.copy(file, to.resolve(name), StandardCopyOption.REPLACE_EXISTING);
                copied++;
            }
        }
        return copied;
    }

    private static void emit(String status, String message) {
        System.out.println(json(status, message));
    }

    private static String json(String status, String message) {
        return "{\"status\":\"" + escape(status) + "\",\"message\":\"" + escape(clip(message)) + "\"}";
    }

    private static String clip(String message) {
        if (message == null || message.isBlank()) {
            return "Решение не прошло проверку.";
        }
        String stripped = message.strip();
        if (stripped.length() <= 1500) {
            return stripped;
        }
        return stripped.substring(0, 1500) + "\n...";
    }

    private static String escape(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }

    private static String clean(String output) {
        return output.replace("/tmp/src/", "").replace("/tmp/classes/", "").strip();
    }

    private static String brief(Throwable throwable) {
        String text = throwable.getClass().getSimpleName();
        if (throwable.getMessage() != null && !throwable.getMessage().isBlank()) {
            text = text + ": " + throwable.getMessage();
        }
        return text;
    }

    private static String readLimited(InputStream input) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        copy(input, output);
        return output.toString(StandardCharsets.UTF_8);
    }

    private static void copy(InputStream input, ByteArrayOutputStream output) {
        byte[] buffer = new byte[2048];
        try (input) {
            int read;
            while ((read = input.read(buffer)) >= 0) {
                int room = OUTPUT_LIMIT - output.size();
                if (room <= 0) {
                    while (input.read(buffer) >= 0) {
                        // drain
                    }
                    break;
                }
                output.write(buffer, 0, Math.min(read, room));
            }
        } catch (IOException ignored) {
            // The caller reports a missing compiler or test result.
        }
    }
}
