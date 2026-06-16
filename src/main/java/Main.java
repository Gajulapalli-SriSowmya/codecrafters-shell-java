import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Main {
    private static final Set<String> BUILTINS = new HashSet<>(Arrays.asList("exit", "echo", "type", "cd", "pwd"));

    public static void main(String[] args) throws Exception {
        InputStream in = System.in;
        StringBuilder inputBuffer = new StringBuilder();
        
        System.out.print("$ ");
        System.out.flush();

        while (true) {
            int rawByte = in.read();
            if (rawByte == -1) {
                break; // EOF / Stream closed
            }

            char c = (char) rawByte;

            if (c == '\t') {
                // Intercept TAB instantly
                String currentInput = inputBuffer.toString();
                String completedText = handleAutocomplete(currentInput);
                
                if (completedText != null) {
                    inputBuffer.append(completedText);
                }
            } else if (c == '\n' || c == '\r') {
                // Process command on Enter
                System.out.println(); // Move to next line for command output
                String command = inputBuffer.toString().trim();
                
                if (!command.isEmpty()) {
                    executeCommand(command);
                }
                
                // Reset buffer and print clean prompt for next cycle
                inputBuffer.setLength(0);
                System.out.print("$ ");
                System.out.flush();
            } else {
                // Regular character: append to buffer and mirror to console
                inputBuffer.append(c);
                System.out.print(c);
                System.out.flush();
            }
        }
    }

    /**
     * Finds match for the partial input, prints the autocomplete difference directly,
     * and returns the auto-completed text string to append to our input buffer.
     */
    private static String handleAutocomplete(String partialInput) {
        String trimmed = partialInput.trim();
        if (trimmed.isEmpty()) {
            System.out.print("\07"); // Bell sound for empty completions
            System.out.flush();
            return null;
        }

        List<String> matches = new ArrayList<>();
        for (String builtin : BUILTINS) {
            if (builtin.startsWith(trimmed)) {
                matches.add(builtin);
            }
        }
        
        Collections.sort(matches);

        if (matches.size() == 1) {
            String matchedBuiltin = matches.get(0);
            // Calculate what remaining text we need to print out (e.g., "ech" -> needs "o ")
            String remainingCompletion = matchedBuiltin.substring(trimmed.length()) + " ";
            
            System.out.print(remainingCompletion);
            System.out.flush();
            return remainingCompletion;
        } else if (matches.size() > 1) {
            // Multiple possibilities found
            System.out.print("\07");
            System.out.flush();
            // Optional: for advanced tests needing multiple option prints on double-tabs, 
            // you can handle display list loops here.
        } else {
            System.out.print("\07");
            System.out.flush();
        }
        return null;
    }

    private static void executeCommand(String input) {
        List<String> tokens = parseArguments(input);
        if (tokens.isEmpty()) {
            return;
        }
        
        List<String> commandArgs = new ArrayList<>();
        String redirectFile = null;
        boolean shouldRedirectStdout = false;
        boolean shouldRedirectStderr = false;
        boolean isAppend = false; 

        // 1. Parse tokens and extract redirection operators (>, 1>, 2>, >>, 1>>, 2>>)
        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            if (token.equals(">") || token.equals("1>")) {
                if (i + 1 < tokens.size()) {
                    redirectFile = tokens.get(i + 1);
                    shouldRedirectStdout = true;
                    shouldRedirectStderr = false;
                    isAppend = false;
                    i++; 
                } else {
                    System.err.println("shell: syntax error near unexpected token 'newline'");
                    return;
                }
            } else if (token.equals(">>") || token.equals("1>>")) {
                if (i + 1 < tokens.size()) {
                    redirectFile = tokens.get(i + 1);
                    shouldRedirectStdout = true;
                    shouldRedirectStderr = false;
                    isAppend = true;
                    i++; 
                } else {
                    System.err.println("shell: syntax error near unexpected token 'newline'");
                    return;
                }
            } else if (token.equals("2>")) {
                if (i + 1 < tokens.size()) {
                    redirectFile = tokens.get(i + 1);
                    shouldRedirectStdout = false;
                    shouldRedirectStderr = true;
                    isAppend = false;
                    i++; 
                } else {
                    System.err.println("shell: syntax error near unexpected token 'newline'");
                    return;
                }
            } else if (token.equals("2>>")) {
                if (i + 1 < tokens.size()) {
                    redirectFile = tokens.get(i + 1);
                    shouldRedirectStdout = false;
                    shouldRedirectStderr = true;
                    isAppend = true;
                    i++; 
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

        // 2. Ensure target redirection file is initialized safely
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
            try {
                if (!targetFile.exists()) {
                    targetFile.createNewFile();
                }
            } catch (IOException e) {
                System.err.println("shell: " + e.getMessage());
            }
        }

        String baseCommand = commandArgs.get(0);

        // 3. Handle Built-in Commands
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
            
            if (shouldRedirectStdout && targetFile != null) {
                writeOutputFile(outputText + "\n", targetFile, isAppend);
            } else {
                System.out.println(outputText);
            }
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
                if (shouldRedirectStderr && targetFile != null) {
                    writeOutputFile(errMessage, targetFile, isAppend);
                } else {
                    System.out.print(errMessage);
                }
            }
            return;
            
        } else if (baseCommand.equals("pwd")) {
            String currentDir = System.getProperty("user.dir");
            if (shouldRedirectStdout && targetFile != null) {
                writeOutputFile(currentDir + "\n", targetFile, isAppend);
            } else {
                System.out.println(currentDir);
            }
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

            if (shouldRedirectStdout && targetFile != null) {
                writeOutputFile(outputText, targetFile, isAppend);
            } else {
                System.out.print(outputText);
            }
            return;
        }

        // 4. Handle External Commands via ProcessBuilder
        ProcessBuilder pb = new ProcessBuilder(commandArgs);
        pb.directory(new File(System.getProperty("user.dir")));

        if (shouldRedirectStdout && targetFile != null) {
            if (isAppend) {
                pb.redirectOutput(ProcessBuilder.Redirect.appendTo(targetFile));
            } else {
                pb.redirectOutput(ProcessBuilder.Redirect.to(targetFile));
            }
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        } else if (shouldRedirectStderr && targetFile != null) {
            pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
            if (isAppend) {
                pb.redirectError(ProcessBuilder.Redirect.appendTo(targetFile));
            } else {
                pb.redirectError(ProcessBuilder.Redirect.to(targetFile));
            }
        } else {
            pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        }

        try {
            Process process = pb.start();
            process.waitFor();
        } catch (IOException | InterruptedException e) {
            String missingCmdErr = baseCommand + ": command not found\n";
            if (shouldRedirectStderr && targetFile != null) {
                writeOutputFile(missingCmdErr, targetFile, isAppend);
            } else {
                System.out.print(missingCmdErr);
            }
        }
    }

    private static void writeOutputFile(String content, File outputFile, boolean append) {
        try {
            if (append) {
                Files.writeString(outputFile.toPath(), content, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } else {
                Files.writeString(outputFile.toPath(), content, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            }
        } catch (IOException e) {
            System.err.print("shell: " + e.getMessage());
        }
    }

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