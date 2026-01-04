package com.app.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;

import javax.tools.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;
import java.util.concurrent.TimeUnit;

@Service
public class CompilerService {

    private static final Logger logger = LoggerFactory.getLogger(CompilerService.class);

    public static class ExecutionResult {
        public boolean compilationSuccess;
        public List<String> compilationErrors;
        public boolean executionSuccess;
        public String output;
        public String error;

        public static ExecutionResult compileError(List<String> errors) {
            ExecutionResult r = new ExecutionResult();
            r.compilationSuccess = false;
            r.compilationErrors = errors;
            return r;
        }

        public static ExecutionResult success(String output) {
            ExecutionResult r = new ExecutionResult();
            r.compilationSuccess = true;
            r.executionSuccess = true;
            r.output = output;
            return r;
        }

        public static ExecutionResult runtimeError(String output, String error) {
            ExecutionResult r = new ExecutionResult();
            r.compilationSuccess = true;
            r.executionSuccess = false;
            r.output = output;
            r.error = error;
            return r;
        }
    }

    // Keep original method for compatibility if needed, or just redirect
    public List<String> compile(String code) {
        return execute(code).compilationErrors;
    }

    public ExecutionResult execute(String code) {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            return ExecutionResult
                    .compileError(List.of("Java Compiler is not available. Ensure you are running on a JDK."));
        }

        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        String className = "Analysis";
        String sourceCode = code;

        // Extract class name
        // Check if code contains a class/interface/enum/record definition
        boolean hasClassDef = java.util.regex.Pattern
                .compile("(?m)^\\s*(?:public\\s+)?(?:class|interface|enum|record)\\s+\\w+").matcher(code).find();

        if (!hasClassDef) {
            // It's a snippet -> Wrap it
            logger.info("Snippet detected. Wrapping in 'Analysis' class.");
            sourceCode = "public class Analysis { public static void main(String[] args) { " + code + " } }";
            className = "Analysis";
        } else {
            // It's a full class -> Extract name
            java.util.regex.Matcher matcher = java.util.regex.Pattern
                    .compile("(?:public\\s+)?(?:class|interface|enum|record)\\s+(\\w+)")
                    .matcher(code);
            if (matcher.find()) {
                className = matcher.group(1);
                logger.info("Full class detected. Class name: {}", className);
            }
        }

        JavaFileObject file = new JavaSourceFromString(className, sourceCode);
        Iterable<? extends JavaFileObject> compilationUnits = Arrays.asList(file);

        Path tempDir;
        try {
            tempDir = Files.createTempDirectory("compile_output_");
        } catch (IOException e) {
            return ExecutionResult.compileError(List.of("Internal Error: Could not create temp directory."));
        }

        try {
            List<String> options = new ArrayList<>();
            options.add("-d");
            options.add(tempDir.toAbsolutePath().toString());

            JavaCompiler.CompilationTask task = compiler.getTask(
                    null, null, diagnostics, options, null, compilationUnits);

            boolean success = task.call();
            logger.debug("Compilation finished. Success: {}", success);

            if (!success) {
                logger.warn("Compilation failed with {} errors.", diagnostics.getDiagnostics().size());
                return ExecutionResult.compileError(
                        diagnostics.getDiagnostics().stream()
                                .map(d -> String.format("Line %d: %s", d.getLineNumber(), d.getMessage(Locale.ENGLISH)))
                                .collect(Collectors.toList()));
            }

            // Compilation Succeeded - Execute it
            return runCode(tempDir, className);

        } finally {
            // Cleanup matches the original logic
            try {
                Files.walk(tempDir)
                        .sorted(Comparator.reverseOrder())
                        .map(Path::toFile)
                        .forEach(java.io.File::delete);
            } catch (IOException e) {
                System.err.println("Warning: Failed to clean up temp directory: " + e.getMessage());
            }
        }
    }

    private ExecutionResult runCode(Path tempDir, String className) {
        long start = System.currentTimeMillis();
        logger.info("Executing class {}...", className);
        try {
            ProcessBuilder pb = new ProcessBuilder("java", "-cp", tempDir.toAbsolutePath().toString(), className);
            // Limit execution time to 5 seconds to prevent infinite loops
            Process process = pb.start();

            // Use separate threads to consume streams asynchronously (prevents deadlocks on
            // full buffers)
            StreamGobbler outputGobbler = new StreamGobbler(process.getInputStream());
            StreamGobbler errorGobbler = new StreamGobbler(process.getErrorStream());
            Thread outThread = new Thread(outputGobbler);
            Thread errThread = new Thread(errorGobbler);
            outThread.start();
            errThread.start();

            boolean finished = process.waitFor(10, TimeUnit.SECONDS);
            logger.debug("Process finished. Time: {}ms, Success: {}",
                    (System.currentTimeMillis() - start), finished);

            if (!finished) {
                process.destroyForcibly();
                return ExecutionResult.runtimeError("",
                        "Error: Execution timed out (Limit: 10s). Check for infinite loops.");
            }

            // Wait for gobblers to finish reading leftovers
            outThread.join();
            errThread.join();
            logger.debug("Execution total time: {}ms", (System.currentTimeMillis() - start));

            String stdout = outputGobbler.getOutput();
            String stderr = errorGobbler.getOutput();

            if (process.exitValue() == 0) {
                return ExecutionResult.success(stdout);
            } else {
                return ExecutionResult.runtimeError(stdout, stderr);
            }

        } catch (Exception e) {
            return ExecutionResult.runtimeError("", "Internal Execution Error: " + e.getMessage());
        }
    }

    private static class StreamGobbler implements Runnable {
        private final java.io.InputStream inputStream;
        private final StringBuilder content = new StringBuilder();

        public StreamGobbler(java.io.InputStream inputStream) {
            this.inputStream = inputStream;
        }

        @Override
        public void run() {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    content.append(line).append("\n");
                }
            } catch (IOException e) {
                // Ignore
            }
        }

        public String getOutput() {
            return content.toString().trim();
        }
    }

    static class JavaSourceFromString extends SimpleJavaFileObject {
        final String code;

        JavaSourceFromString(String name, String code) {
            super(URI.create("string:///" + name.replace('.', '/') + Kind.SOURCE.extension), Kind.SOURCE);
            this.code = code;
        }

        @Override
        public CharSequence getCharContent(boolean ignoreEncodingErrors) {
            return code;
        }
    }
}
