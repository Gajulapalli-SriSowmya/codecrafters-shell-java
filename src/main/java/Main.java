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
                // Extract everything after "echo " (5 characters)
                System.out.println(input.substring(5));
            } 
            
            // 3. Handle unrecognized commands
            else {
                System.out.println(input + ": command not found");
            }
        }
    }
}