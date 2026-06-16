import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);
        
        while (true) {
            System.out.print("$ ");
            if (!scanner.hasNextLine()) {
                break;
            }
            String input = scanner.nextLine().trim();
            
            if (input.isEmpty()) {
                continue;
            }
            
            if (input.equals("exit 0")) {
                System.exit(0);
            }
            
            executeCommand(input);
        }
    }

    private static void executeCommand(String input) {
        // 1. Parse tokens while respecting quotes and backslashes
        List<String> tokens = parseArguments(input);
        if (tokens.isEmpty()) {
            return;
        }
        
        List<String> commandArgs = new ArrayList<>();
        String redirectFile = null;
        boolean shouldRedirect = false;

        // 2. Separate executable arguments from redirection operators
        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            if (token.equals(">") || token.equals("1>")) {
                if (i + 1 < tokens.size()) {
                    redirectFile = tokens.get(i + 1);
                    shouldRedirect = true;
                    i++; // Skip filename token
                } else {
                    System.err.println("shell: syntax error near unexpected token 'newline'");
                    return;
                }
            } else {
                commandArgs.add(token);
            }
        }

        if (commandArgs.isEmpty()) {
            return;
        }

        String baseCommand = commandArgs.get(0);

        // 3. Handle Built-in Commands (echo, cd, pwd, etc.)
        if (baseCommand.equals("echo")) {
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i < commandArgs.size(); i++) {
                sb.append(commandArgs.get(i)).append(i == commandArgs.size() - 1 ? "" : " ");
            }
            String outputText = sb.toString();

            if (shouldRedirect && redirectFile != null) {
                try {
                    java.nio.file.Files.writeString(java.nio.file.Path.of(redirectFile), outputText + "\n");
                } catch (IOException e) {
                    System.err.println("shell: " + e.getMessage());
                }
            } else {
                System.out.println(outputText);
            }
            return;
            
        } else if (baseCommand.equals("cd")) {
            // Implement cd built-in navigation
            String targetPath = "~"; 
            if (commandArgs.size() > 1) {
                targetPath = commandArgs.get(1);
            }

            // Handle home directory shortcuts if requested
            if (targetPath.equals("~")) {
                targetPath = System.getenv("HOME");
                if (targetPath == null) {
                    targetPath = System.getProperty("user.home");
                }
            }

            File targetDir = new File(targetPath);
            // If it's relative, resolve it against the shell's current working directory
            if (!targetDir.isAbsolute()) {
                targetDir = new File(System.getProperty("user.dir"), targetPath);
            }

            if (targetDir.exists() && targetDir.isDirectory()) {
                try {
                    // Canonical path resolves updates like '.' and '..' cleanly
                    System.setProperty("user.dir", targetDir.getCanonicalPath());
                } catch (IOException e) {
                    System.setProperty("user.dir", targetDir.getAbsolutePath());
                }
            } else {
                System.out.println("cd: " + targetPath + ": No such file or directory");
            }
            return;
            
        } else if (baseCommand.equals("pwd")) {
            String currentDir = System.getProperty("user.dir");
            if (shouldRedirect && redirectFile != null) {
                try {
                    java.nio.file.Files.writeString(java.nio.file.Path.of(redirectFile), currentDir + "\n");
                } catch (IOException e) {
                    System.err.println("shell: " + e.getMessage());
                }
            } else {
                System.out.println(currentDir);
            }
            return;
        }

        // 4. Handle External Commands via ProcessBuilder
        ProcessBuilder pb = new ProcessBuilder(commandArgs);
        
        // Ensure the external command runs inside our tracked working directory context
        pb.directory(new File(System.getProperty("user.dir")));

        if (shouldRedirect && redirectFile != null) {
            File outputFile = new File(redirectFile);
            // Handle relative redirection paths correctly
            if (!outputFile.isAbsolute()) {
                outputFile = new File(System.getProperty("user.dir"), redirectFile);
            }
            
            File parent = outputFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            pb.redirectOutput(ProcessBuilder.Redirect.to(outputFile));
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        } else {
            pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        }

        try {
            Process process = pb.start();
            process.waitFor();
        } catch (IOException | InterruptedException e) {
            System.out.println(baseCommand + ": command not found");
        }
    }

    /**
     * Tokenizer helper that parses strings into arguments while respecting quotes and escapes.
     */
    private static List<String> parseArguments(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder currentToken = new StringBuilder();
        
        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;
        boolean escaped = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (escaped) {
                currentToken.append(c);
                escaped = false;
            } else if (c == '\\' && !inSingleQuotes) {
                if (inDoubleQuotes) {
                    if (i + 1 < input.length() && (input.charAt(i + 1) == '"' || input.charAt(i + 1) == '\\' || input.charAt(i + 1) == '$' || input.charAt(i + 1) == '\n')) {
                        escaped = true;
                    } else {
                        currentToken.append(c);
                    }
                } else {
                    escaped = true;
                }
            } else if (c == '\'' && !inDoubleQuotes) {
                inSingleQuotes = !inSingleQuotes;
            } else if (c == '"' && !inSingleQuotes) {
                inDoubleQuotes = !inDoubleQuotes;
            } else if (Character.isWhitespace(c) && !inSingleQuotes && !inDoubleQuotes) {
                if (currentToken.length() > 0) {
                    tokens.add(currentToken.toString());
                    currentToken.setLength(0);
                }
            } else {
                currentToken.append(c);
            }
        }
        
        if (currentToken.length() > 0) {
            tokens.add(currentToken.toString());
        }

        return tokens;
    }
}