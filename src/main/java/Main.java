import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        // 1. Display the prompt
        System.out.print("$ ");

        // 2. Read the user's input
        Scanner scanner = new Scanner(System.in);
        String input = scanner.nextLine();

        // 3. Print the exact error message format
        System.out.println(input + ": command not found");
    }
}