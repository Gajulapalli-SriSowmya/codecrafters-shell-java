import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            String input = scanner.nextLine().trim();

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
                
                // Check if the command is a known shell builtin
                if (commandToCheck.equals("echo") || 
                    commandToCheck.equals("exit") || 
                    commandToCheck.equals("type")) {
                    System.out.println(commandToCheck + " is a shell builtin");
                } else {
                    System.out.println(commandToCheck + ": not found");
                }
            }
            
            // 4. Handle unrecognized commands
            else {
                System.out.println(input + ": command not found");
            }
        }
    }
}