package com.app;

import com.app.service.CompilerService;
import java.util.List;

public class DebugCompiler {
    public static void main(String[] args) {
        CompilerService service = new CompilerService();
        String code = "public class ReverseString {\n" +
                "    public static String reverse(String s) {\n" +
                "        char[] arr = s.toCharArray();\n" +
                "        int i = 0, j = arr.length - 1;\n" +
                "\n" +
                "        while (i < j) {\n" +
                "            char temp = arr[i];\n" +
                "            arr[i] = arr[j];\n" +
                "            arr[j] = temp;\n" +
                "            i++;\n" +
                "            j--;\n" +
                "        }\n" +
                "        return new String(arr);\n" +
                "    }\n" +
                "\n" +
                "    public static void main(String[] args) {\n" +
                "        System.out.println(reverse(\"asd));\n" +
                "    }\n" +
                "}";
        CompilerService.ExecutionResult result = service.execute(code);
        System.out.println("--- Compilation Errors ---");
        result.compilationErrors.forEach(System.out::println);
        System.out.println("--- End ---");
    }
}
