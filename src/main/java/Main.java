import java.util.Scanner;
import java.util.Set;

public class Main {
    // Keep track of all recognized builtins
    private static final Set<String> BUILTINS = Set.of("exit", "echo", "type", "pwd", "jobs");

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.family);
        
        while (true) {
            System.out.print("$ ");
            if (!scanner.hasNextLine()) break;
            
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) continue;
            
            // Split input into command and arguments
            String[] parts = input.split(" ");
            String command = parts[0];
            
            // Handle builtins
            if (BUILTINS.contains(command)) {
                handleBuiltin(command, parts);
            } else {
                // Handle external commands or invalid commands
                handleExternalCommand(command, parts);
            }
        }
    }