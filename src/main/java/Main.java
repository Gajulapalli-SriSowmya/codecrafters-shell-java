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

            // Cleanly split the input by any whitespace into a command and its arguments
            String[] tokens = input.split("\\s+");
            String command = tokens[0];

            // 1. Handle the exit builtin command
            if (command.equals("exit")) {
                break;
            }
            
            // 2. Handle the echo builtin command
            else if (command.equals("echo")) {
                // Reconstruct the echo string omitting the command itself
                List<String> echoArgs = new ArrayList<>();
                for (int i = 1; i < tokens.length; i++) {
                    echoArgs.add(tokens[i]);
                }
                System.out.println(String.join(" ", echoArgs));
            } 
            
            // 3. Handle the type builtin command
            else if (command.equals("type")) {
                if (tokens.length < 2) {
                    continue;
                }
                String commandToCheck = tokens[1];
                
                if (commandToCheck.equals("echo") || 
                    commandToCheck.equals("exit") || 
                    commandToCheck.equals("type")) {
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
            
            // 4. Handle External Programs (The fix for this stage)
            else {
                String path = getPath(command);
                if (path != null) {
                    List<String> commandList = new ArrayList<>();
                    // Pass the command name itself as Arg #0 (avoids full path mismatches)
                    commandList.add(command); 
                    for (int i = 1; i < tokens.length; i++) {
                        commandList.add(tokens[i]);
                    }

                    ProcessBuilder pb = new ProcessBuilder(commandList);
                    pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
                    pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                    pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                    
                    Process process = pb.start();
                    process.waitFor();
                } else {
                    System.out.println(input + ": command not found");
                }
            }
        }
    }

    // Safely locates the binary path inside the PATH environment variable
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