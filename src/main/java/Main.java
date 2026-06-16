import java.io.File;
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

            // 1. Handle the exit builtin command
            if (input.equals("exit 0") || input.equals("exit")) {
                break;
            }
            
            // 2. Handle the echo builtin command
            else if (input.startsWith("echo ")) {
                System.out.println(input.substring(5));
            } 
            
            // 3. Handle the type builtin command
            else if (input.startsWith("type ")) {
                String commandToCheck = input.substring(5).trim();
                
                // Step 1: Check if it is a shell builtin
                if (commandToCheck.equals("echo") || 
                    commandToCheck.equals("exit") || 
                    commandToCheck.equals("type")) {
                    System.out.println(commandToCheck + " is a shell builtin");
                } else {
                    // Step 2: Search for the executable in the PATH directories
                    String pathEnv = System.getenv("PATH");
                    boolean found = false;

                    if (pathEnv != null) {
                        // Use File.pathSeparator to safely split paths on both Linux (:) and Windows (;)
                        String[] directories = pathEnv.split(File.pathSeparator);
                        
                        for (String dir : directories) {
                            File file = new File(dir, commandToCheck);
                            // Check if file exists and has execute permissions
                            if (file.exists() && file.canExecute()) {
                                System.out.println(commandToCheck + " is " + file.getAbsolutePath());
                                found = true;
                                break;
                            }
                        }
                    }

                    if (!found) {
                        System.out.println(commandToCheck + ": not found");
                    }
                }
            }
            
            // 4. Handle unrecognized commands
            else {
                System.out.println(input + ": command not found");
            }
        }
    }
}