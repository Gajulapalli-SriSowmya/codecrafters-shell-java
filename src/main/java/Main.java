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

            // Split the input into command and its arguments
            String[] tokens = input.split("\\s+");
            String command = tokens[0];

            // 1. Handle the exit builtin command
            if (command.equals("exit")) {
                break;
            }
            
            // 2. Handle the echo builtin command
            else if (command.equals("echo")) {
                List<String> echoArgs = new ArrayList<>();
                for (int i = 1; i < tokens.length; i++) {
                    echoArgs.add(tokens[i]);
                }
                System.out.println(String.join(" ", echoArgs));
            } 
            
            // 3. Handle the pwd builtin command
            else if (command.equals("pwd")) {
                // Dynamically prints the updated user.dir property
                System.out.println(System.getProperty("user.dir"));
            }
            
            // 4. Handle the cd builtin command (The new addition)
            else if (command.equals("cd")) {
                if (tokens.length < 2) {
                    continue; // Skip if no directory is specified
                }
                String targetPath = tokens[1];
                File directory = new File(targetPath);

                if (directory.exists() && directory.isDirectory()) {
                    // Update our shell's current working directory context
                    System.setProperty("user.dir", directory.getAbsolutePath());
                } else {
                    System.out.println("cd: " + targetPath + ": No such file or directory");
                }
            }
            
            // 5. Handle the type builtin command
            else if (command.equals("type")) {
                if (tokens.length < 2) {
                    continue;
                }
                String commandToCheck = tokens[1];
                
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
            
            // 6. Handle External Programs
            else {
                String path = getPath(command);
                if (path != null) {
                    List<String> commandList = new ArrayList<>();
                    commandList.add(command); 
                    for (int i = 1; i < tokens.length; i++) {
                        commandList.add(tokens[i]);
                    }

                    ProcessBuilder pb = new ProcessBuilder(commandList);
                    
                    // Crucial: Pass our tracked directory state to the external process environment
                    pb.directory(new File(System.getProperty("user.dir")));
                    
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