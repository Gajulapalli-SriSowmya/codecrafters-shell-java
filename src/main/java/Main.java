import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ShellRedirector {

    public static void executeCommand(String input) {
        // Simple split by space (adjust if your shell handles quotes/escapes)
        String[] tokens = input.trim().split("\\s+");
        if (tokens.length == 0 || tokens[0].isEmpty()) {
            return;
        }

        List<String> commandArgs = new ArrayList<>();
        String redirectFile = null;
        boolean shouldRedirect = false;

        // Step 1: Parse tokens to separate the command from the redirection
        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i];
            if (token.equals(">") || token.equals("1>")) {
                if (i + 1 < tokens.length) {
                    redirectFile = tokens[i + 1];
                    shouldRedirect = true;
                    // Skip the file token in the next iteration
                    i++; 
                } else {
                    System.err.println("shell: syntax error near unexpected token 'newline'");
                    return;
                }
            } else {
                commandArgs.add(token);
            }
        }

        // Step 2: Configure ProcessBuilder
        ProcessBuilder pb = new ProcessBuilder(commandArgs);

        if (shouldRedirect && redirectFile != null) {
            File outputFile = new File(redirectFile);
            
            // Ensure parent directories exist if necessary
            File parent = outputFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            // Redirect standard output (fd 1) to the file (overwrites automatically)
            pb.redirectOutput(ProcessBuilder.Redirect.to(outputFile));
            
            // Explicitly keep error stream inheriting the terminal standard error
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        } else {
            // Normal execution: inherit both stdout and stderr
            pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        }

        // Step 3: Run the process
        try {
            Process process = pb.start();
            process.waitFor(); // Wait for the command to finish
        } catch (IOException | InterruptedException e) {
            // If command doesn't exist or fails to launch
            System.out.println(tokens[0] + ": command not found");
        }
    }
}