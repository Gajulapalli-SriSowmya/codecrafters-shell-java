import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

public class Main {
    // Reference list of all shell builtins
    private static final Set<String> BUILTINS = new HashSet<>(Arrays.asList("exit", "echo", "type", "cd", "pwd"));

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
        boolean shouldRedirectStdout = false;
        boolean shouldRedirectStderr = false;

        // 2. Separate executable arguments from redirection operators (>, 1>, 2>)
        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            if (token.equals(">") || token.equals("1>")) {
                if (i + 1 < tokens.size()) {
                    redirectFile = tokens.get(i + 1);
                    shouldRedirectStdout = true;
                    i++; // Skip filename token
                } else {
                    System.err.println("shell: syntax error near unexpected token 'newline'");
                    return;
                }
            } else if (token.equals("2>")) {
                if (i + 1 < tokens.size()) {
                    redirectFile = tokens.get(i + 1);
                    shouldRedirectStderr = true;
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

        // 3. Handle Built-in Commands (exit, echo, cd, pwd, type)
        if (baseCommand.equals("exit")) {
            int exitCode = 0;
            if (commandArgs.size() > 1) {
                try {
                    exitCode = Integer.parseInt(commandArgs.get(1));
                } catch (NumberFormatException e) {
                    exitCode = 0;
                }
            }
            System.exit(exitCode);
            return;

        } else if (baseCommand.equals("echo")) {
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i < commandArgs.size(); i++) {
                sb.append(commandArgs.get(i)).append(i == commandArgs.size() - 1 ? "" : " ");
            }
            String outputText = sb.toString();
            
            // echo writes to stdout normally, so we only divert if redirecting stdout
            writeOutput(outputText + "\n", shouldRedirectStdout, redirectFile);
            return;
            
        } else if (baseCommand.equals("cd")) {
            String targetPath = "~"; 
            if (commandArgs.size() > 1) {
                targetPath = commandArgs.get(1);
            }

            if (targetPath.equals("~")) {
                targetPath = System.getenv("HOME");
                if (targetPath == null) {
                    targetPath = System.getProperty("user.home");
                }
            }

            File targetDir = new File(targetPath);
            if (!targetDir.isAbsolute()) {
                targetDir = new File(System.getProperty("user.dir"), targetPath);
            }

            if (targetDir.exists() && targetDir.isDirectory()) {
                try {
                    System.setProperty("user.dir", targetDir.getCanonicalPath());
                } catch (IOException e) {
                    System.setProperty("user.dir", targetDir.getAbsolutePath());
                }
            } else {
                String errMessage = "cd: " + targetPath + ": No such file or directory\n";
                // If cd fails and stderr is redirected, send it to the file
                if (shouldRedirectStderr && redirectFile != null) {
                    writeOutputFile(errMessage, redirectFile);
                } else {
                    System.out.print(errMessage);
                }
            }
            return;
            
        } else if (baseCommand.equals("pwd")) {
            String currentDir = System.getProperty("user.dir");
            writeOutput(currentDir + "\n", shouldRedirectStdout, redirectFile);
            return;

        } else if (baseCommand.equals("type")) {
            if (commandArgs.size() < 2) {
                return;
            }
            String testCommand = commandArgs.get(1);
            String outputText;

            if (BUILTINS.contains(testCommand)) {
                outputText = testCommand + " is a shell builtin\n";
            } else {
                String pathEnv = System.getenv("PATH");
                String foundPath = null;
                if (pathEnv != null) {
                    String[] paths = pathEnv.split(File.pathSeparator);
                    for (String path : paths) {
                        File file = new File(path, testCommand);
                        if (file.exists() && file.isFile() && file.canExecute()) {
                            foundPath = file.getAbsolutePath();
                            break;
                        }
                    }
                }

                if (foundPath != null) {
                    outputText = testCommand + " is " + foundPath + "\n";
                } else {
                    outputText = testCommand + ": not found\n";
                }
            }

            writeOutput(outputText, shouldRedirectStdout, redirectFile);
            return;
        }

        // 4. Handle External Commands via ProcessBuilder
        ProcessBuilder pb = new ProcessBuilder(commandArgs);
        pb.directory(new File(System.getProperty("user.dir")));

        // Setup File paths properly if any redirection is active
        File targetFile = null;
        if (redirectFile != null) {
            targetFile = new File(redirectFile);
            if (!targetFile.isAbsolute()) {
                targetFile = new File(System.getProperty("user.dir"), redirectFile);
            }
            File parent = targetFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
        }

        // Apply redirection channels matching the operators captured
        if (shouldRedirectStdout && targetFile != null) {
            pb.redirectOutput(ProcessBuilder.Redirect.to(targetFile));
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        } else if (shouldRedirectStderr && targetFile != null) {
            pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
            pb.redirectError(ProcessBuilder.Redirect.to(targetFile));
        } else {
            pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        }

        try {
            Process process = pb.start();
            process.waitFor();
        } catch (IOException | InterruptedException e) {
            String missingCmdErr = baseCommand + ": command not found\n";
            if (shouldRedirectStderr && redirectFile != null) {
                writeOutputFile(missingCmdErr, redirectFile);
            } else {
                System.out.print(missingCmdErr);
            }
        }
    }

    /**
     * Helper to write output strings to console or to file for standard output redirection
     */
    private static void writeOutput(String content, boolean shouldRedirect, String redirectFile) {
        if (shouldRedirect && redirectFile != null) {
            writeOutputFile(content, redirectFile);
        } else {
            System.out.print(content);
        }
    }

    /**
     * Helper to write raw content to a file cleanly
     */
    private static void writeOutputFile(String content, String redirectFile) {
        try {
            File outputFile = new File(redirectFile);
            if (!outputFile.isAbsolute()) {
                outputFile = new File(System.getProperty("user.dir"), redirectFile);
            }
            File parent = outputFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            java.nio.file.Files.writeString(outputFile.toPath(), content);
        } catch (IOException e) {
            System.err.print("shell: " + e.getMessage());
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