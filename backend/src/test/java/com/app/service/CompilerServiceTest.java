package com.app.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class CompilerServiceTest {

    @Autowired
    private CompilerService compilerService;

    @Test
    public void testExecuteSuccess() {
        String code = "System.out.println(\"Hello World\");";
        CompilerService.ExecutionResult result = compilerService.execute(code);

        assertTrue(result.compilationSuccess);
        assertTrue(result.executionSuccess);
        assertEquals("Hello World", result.output.trim());
    }

    @Test
    public void testExecuteCompilationFailure() {
        String code = "invalid code;";
        CompilerService.ExecutionResult result = compilerService.execute(code);

        assertFalse(result.compilationSuccess);
        assertFalse(result.compilationErrors.isEmpty());
    }

    @Test
    public void testExecuteWithClassDefinition() {
        String code = "public class MyTest { public static void main(String[] args) { System.out.println(\"Inside Class\"); } }";
        CompilerService.ExecutionResult result = compilerService.execute(code);

        assertTrue(result.compilationSuccess);
        assertTrue(result.executionSuccess);
        assertEquals("Inside Class", result.output.trim());
    }

    @Test
    public void testExecuteTimeout() {
        String code = "while(true);";
        // Note: This test might take 10 seconds due to the timeout logic
        CompilerService.ExecutionResult result = compilerService.execute(code);

        assertTrue(result.compilationSuccess);
        assertFalse(result.executionSuccess);
        assertTrue(result.error.contains("Execution timed out"));
    }
}
