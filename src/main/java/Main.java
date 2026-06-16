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
            String input = scanner.nextLine().trim();
            
            if (input.isEmpty()) {
                continue;
            }
            
            if (input.equals("exit 0")) {
                System.exit(0);
            }
            
            // Execute the entered command line
            executeCommand(input);
        }
    }

    private static void executeCommand(String input) {
        // Basic split by space 
        String[] tokens = input.split("\\s+");
        
        List<String> commandArgs = new ArrayList<>();
        String redirectFile = null;
        boolean shouldRedirect = false;

        // 1. Parse tokens to separate the executable command from the redirection
        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i];
            if (token.equals(">") || token.equals("1>")) {
                if (i + 1 < tokens.length) {
                    redirectFile = tokens[i + 1];
                    shouldRedirect = true;
                    i++; // Skip the filename token in the next loop pass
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

        // 2. Handle Built-ins (like echo) so they respect redirection too
        String baseCommand = commandArgs.get(0);
        if (baseCommand.equals("echo")) {
            // Reconstruct echo string safely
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
        }

        // 3. Handle External Commands (ls, cat, etc.) via ProcessBuilder
        ProcessBuilder pb = new ProcessBuilder(commandArgs);

        if (shouldRedirect && redirectFile != null) {
            File outputFile = new File(redirectFile);
            
            // Ensure parent directories exist automatically
            File parent = outputFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            // Redirect stdout (1) to the file (overwrites contents naturally)
            pb.redirectOutput(ProcessBuilder.Redirect.to(outputFile));
            
            // Keep stderr pointing directly to the inherited console stream
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        } else {
            // Normal fallback: inherit everything to terminal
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
}