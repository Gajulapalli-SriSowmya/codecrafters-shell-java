import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                continue;
            }

            // Parse the command line into tokens, respecting quotes and backslashes
            List<String> tokens = parseCommandLine(input);
            if (tokens.isEmpty()) {
                continue;
            }
            
            String command = tokens.get(0);

            // 1. Handle the exit builtin command
            if (command.equals("exit")) {
                break;
            }
            
            // 2. Handle the echo builtin command
            else if (command.equals("echo")) {
                List<String> echoArgs = new ArrayList<>();
                for (int i = 1; i < tokens.size(); i++) {
                    echoArgs.add(tokens.get(i));
                }
                // Check if echo itself is trying to redirect output
                handleEchoWithRedirect(echoArgs);
            } 
            
            // 3. Handle the pwd builtin command
            else if (command.equals("pwd")) {
                System.out.println(System.getProperty("user.dir"));
            }
            
            // 4. Handle the cd builtin command
            else if (command.equals("cd")) {
                if (tokens.size() < 2) {
                    continue; 
                }
                String targetPath = tokens.get(1);
                
                if (targetPath.equals("~")) {
                    targetPath = System.getenv("HOME");
                } else if (targetPath.startsWith("~/")) {
                    targetPath = System.getenv("HOME") + targetPath.substring(1);
                }

                File directory;
                if (targetPath.startsWith("/")) {
                    directory = new File(targetPath);
                } else {
                    directory = new File(System.getProperty("user.dir"), targetPath);
                }

                try {
                    File canonicalDir = directory.getCanonicalFile();
                    if (canonicalDir.exists() && canonicalDir.isDirectory()) {
                        System.setProperty("user.dir", canonicalDir.getAbsolutePath());
                    } else {
                        System.out.println("cd: " + tokens.get(1) + ": No such file or directory");
                    }
                } catch (Exception e) {
                    System.out.println("cd: " + tokens.get(1) + ": No such file or directory");
                }
            }
            
            // 5. Handle the type builtin command
            else if (command.equals("type")) {
                if (tokens.size() < 2) {
                    continue;
                }
                String commandToCheck = tokens.get(1);
                
                if (commandToCheck.equals("echo") || 
                    commandToCheck.equals("exit") || 
                    commandToCheck.equals("type") ||
                    commandToCheck.equals("pwd") ||
                    commandToCheck.equals("cd")) {
                    System.out.println(commandToCheck + " is a shell builtin");
                } else {
                    String path = getPath(commandToCheck);
                    if (path != null) {
                        System.out.println(commandToCheck + " is " + path);
                    } else {
                        System.out.println(commandToCheck + ": not found");
                    }
                }
            }
            
            // 6. Handle External Programs (With Redirection Support)
            else {
                String path = getPath(command);
                if (path != null) {
                    List<String> commandList = new ArrayList<>();
                    commandList.add(command);
                    
                    String redirectFile = null;
                    boolean appendMode = false;

                    // Scan arguments for redirection operators
                    for (int i = 1; i < tokens.size(); i++) {
                        String token = tokens.get(i);
                        if (token.equals(">") || token.equals("1>")) {
                            if (i + 1 < tokens.size()) {
                                redirectFile = tokens.get(i + 1);
                                i++; // Skip file token
                            }
                        } else if (token.equals(">>") || token.equals("1>>")) {
                            if (i + 1 < tokens.size()) {
                                redirectFile = tokens.get(i + 1);
                                appendMode = true;
                                i++; // Skip file token
                            }
                        } else {
                            commandList.add(token);
                        }
                    }

                    ProcessBuilder pb = new ProcessBuilder(commandList);
                    pb.directory(new File(System.getProperty("user.dir")));
                    
                    pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
                    pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                    
                    // Route standard output based on presence of a file target
                    if (redirectFile != null) {
                        File file = new File(System.getProperty("user.dir"), redirectFile);
                        if (appendMode) {
                            pb.redirectOutput(ProcessBuilder.Redirect.appendTo(file));
                        } else {
                            pb.redirectOutput(ProcessBuilder.Redirect.to(file));
                        }
                    } else {
                        pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                    }
                    
                    Process process = pb.start();
                    process.waitFor();
                } else {
                    System.out.println(input + ": command not found");
                }
            }
        }
    }

    // Helper to process internal echo redirection if present
    private static void handleEchoWithRedirect(List<String> args) throws Exception {
        List<String> outputArgs = new ArrayList<>();
        String redirectFile = null;
        boolean appendMode = false;

        for (int i = 0; i < args.size(); i++) {
            String arg = args.get(i);
            if (arg.equals(">") || arg.equals("1>")) {
                if (i + 1 < args.size()) {
                    redirectFile = args.get(i + 1);
                    break;
                }
            } else if (arg.equals(">>") || arg.equals("1>>")) {
                if (i + 1 < args.size()) {
                    redirectFile = args.get(i + 1);
                    appendMode = true;
                    break;
                }
            } else {
                outputArgs.add(arg);
            }
        }

        String content = String.join(" ", outputArgs);
        if (redirectFile != null) {
            File file = new File(System.getProperty("user.dir"), redirectFile);
            java.nio.file.OpenOption[] options;
            if (appendMode) {
                options = new java.nio.file.OpenOption[]{
                    java.nio.file.StandardOpenOption.CREATE, 
                    java.nio.file.StandardOpenOption.APPEND
                };
            } else {
                options = new java.nio.file.OpenOption[]{
                    java.nio.file.StandardOpenOption.CREATE, 
                    java.nio.file.StandardOpenOption.TRUNCATE_EXISTING, 
                    java.nio.file.StandardOpenOption.WRITE
                };
            }
            java.nio.file.Files.writeString(file.toPath(), content + "\n", options);
        } else {
            System.out.println(content);
        }
    }

    private static List<String> parseCommandLine(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder currentToken = new StringBuilder();
        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (inSingleQuotes) {
                if (c == '\'') {
                    inSingleQuotes = false;
                } else {
                    currentToken.append(c);
                }
            } else if (inDoubleQuotes) {
                if (c == '"') {
                    inDoubleQuotes = false;
                } else if (c == '\\' && i + 1 < input.length()) {
                    char nextChar = input.charAt(i + 1);
                    if (nextChar == '"' || nextChar == '\\' || nextChar == '$' || nextChar == '\n') {
                        currentToken.append(nextChar);
                        i++;
                    } else {
                        currentToken.append(c);
                    }
                } else {
                    currentToken.append(c);
                }
            } else {
                if (c == '\'') {
                    inSingleQuotes = true;
                } else if (c == '"') {
                    inDoubleQuotes = true;
                } else if (c == '\\' && i + 1 < input.length()) {
                    currentToken.append(input.charAt(i + 1));
                    i++;
                } else if (Character.isWhitespace(c)) {
                    if (currentToken.length() > 0) {
                        tokens.add(currentToken.toString());
                        currentToken.setLength(0);
                    }
                } else {
                    currentToken.append(c);
                }
            }
        }

        if (currentToken.length() > 0) {
            tokens.add(currentToken.toString());
        }

        return tokens;
    }

    private static String getPath(String command) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null) return null;

        String[] directories = pathEnv.split(File.pathSeparator);
        for (String dir : directories) {
            File file = new File(dir, command);
            if (file.exists() && file.canExecute()) {
                return file.getAbsolutePath();
            }
        }
        return null;
    }
}