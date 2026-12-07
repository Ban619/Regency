import javax.tools.ToolProvider;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public final class Portal {
    private Portal() {}

    public static void main(String[] args) throws IOException, InterruptedException {
        Path projectRoot = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        List<Path> sourceRoots = List.of(
                projectRoot.resolve("front").resolve("src"),
                projectRoot.resolve("back").resolve("src"));
        if (sourceRoots.stream().anyMatch(sourceRoot -> !Files.isDirectory(sourceRoot))) {
            System.err.println("Run Portal.java from the project folder containing front\\src and back\\src.");
            System.exit(1);
        }

        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            System.err.println("A JDK 17 or newer is required. A JRE alone cannot compile the portal.");
            System.exit(1);
        }

        Path classes = projectRoot.resolve("build").resolve("classes");
        deleteTree(classes);
        Files.createDirectories(classes);

        List<String> compileArgs = new ArrayList<>(List.of(
                "--release", "17", "-encoding", "UTF-8", "-d", classes.toString()));
        List<String> sourceFiles = new ArrayList<>();
        for (Path sourceRoot : sourceRoots) {
            try (Stream<Path> files = Files.walk(sourceRoot)) {
                sourceFiles.addAll(files.filter(path -> Files.isRegularFile(path)
                                && path.toString().endsWith(".java"))
                        .map(Path::toString)
                        .toList());
            }
        }
        sourceFiles.sort(String::compareTo);
        if (sourceFiles.isEmpty()) {
            System.err.println("No Java source files found under front\\src or back\\src.");
            System.exit(1);
        }
        compileArgs.addAll(sourceFiles);

        System.out.println("[Portal] Compiling application sources...");
        int compileResult = compiler.run(null, System.out, System.err,
                compileArgs.toArray(String[]::new));
        if (compileResult != 0) {
            System.exit(compileResult);
        }
        if (List.of(args).contains("--compile-only")) {
            System.out.println("[Portal] Compile completed successfully.");
            return;
        }

        Path javaExecutable = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").toLowerCase().contains("win") ? "java.exe" : "java");
        List<String> command = List.of(javaExecutable.toString(),
                "-Dnica.portal.projectRoot=" + projectRoot,
                "-cp", classes.toString(), "main");
        System.out.println("[Portal] Starting Swing application...");
        int exitCode = new ProcessBuilder(command).inheritIO().start().waitFor();
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    private static void deleteTree(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(directory)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }
}
