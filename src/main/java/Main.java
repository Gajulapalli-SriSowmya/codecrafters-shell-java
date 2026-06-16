import java.util.Scanner;
import java.util.Set;
import java.util.Arrays;

public class Main {
    // 1. The Builtin Set including "jobs"
    private static final Set<String> BUILTINS = Set.of("exit", "echo", "type", "pwd", "jobs");

    public static void main(String[] args) {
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
            
            String[] parts = input.split(" ");
            String command = parts[0];
            
            if (BUILTINS.contains(command)) {
                handleBuiltin(command, parts);
            } else {
                handleExternalCommand(command, parts);
            }
        }
    }

    private static void handleBuiltin(String command, String[] parts) {
        switch (command) {
            case "exit":
                System.exit(0);
                break;
                
            case "echo":
                if (parts.length > 1) {
                    System.out.println(String.join(" ", Arrays.copyOfRange(parts, 1, parts.length)));
                } else {
                    System.out.println();
                }
                break;
                
            case "type":
                if (parts.length > 1) {
                    String target = parts[1];
                    if (BUILTINS.contains(target)) {
                        System.out.println(target + " is a shell builtin");
                    } else {
                        // Your existing PATH parsing logic goes here
                        System.out.println(target + " not found");
                    }
                }
                break;
                
            case "pwd":
                System.out.println(System.getProperty("user.dir"));
                break;
                
            case "jobs":
                // 2. Empty implementation: does nothing and returns to prompt
                break;
        }
    }

    private static void handleExternalCommand(String command, String[] parts) {
        // Your existing logic for running system executables
        System.out.println(command + ": command not found");
    }
}