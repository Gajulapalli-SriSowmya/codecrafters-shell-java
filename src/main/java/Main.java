import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ShellCompletion {

    public static String handleTabCompletion(String currentInput) {
        // 1. Isolate the last argument/token the user is typing
        int lastSpaceIdx = currentInput.lastIndexOf(' ');
        String prefixText = (lastSpaceIdx == -1) ? "" : currentInput.substring(0, lastSpaceIdx + 1);
        String partialWord = (lastSpaceIdx == -1) ? currentInput : currentInput.substring(lastSpaceIdx + 1);

        String dirPathString;
        String prefix;

        // 2. Determine the target directory and the matching prefix
        if (partialWord.contains("/")) {
            int lastSlashIdx = partialWord.lastIndexOf('/');
            // Everything up to and including the last '/' is the directory path
            dirPathString = partialWord.substring(0, lastSlashIdx + 1);
            // Everything after it is the prefix to match
            prefix = partialWord.substring(lastSlashIdx + 1);
        } else {
            // No slash means we look in the current working directory
            dirPathString = "";
            prefix = partialWord;
        }

        // Resolve the directory relative to the current working directory
        Path searchDir = Paths.get(dirPathString.isEmpty() ? "." : dirPathString);

        // 3. Ensure the target directory actually exists and is a directory
        if (!Files.isDirectory(searchDir)) {
            return currentInput; 
        }

        try (Stream<Path> stream = Files.list(searchDir)) {
            // 4. Find all files/folders in that directory that start with the prefix
            List<String> matches = stream
                    .map(p -> p.getFileName().toString())
                    .filter(name -> name.startsWith(prefix))
                    .collect(Collectors.toList());

            // 5. If exactly ONE match is found, perform the completion
            if (matches.size() == 1) {
                String matchedName = matches.get(0);
                
                // Reconstruct the full path replacement
                String completedWord = dirPathString + matchedName;
                
                // Return the complete updated command line + trailing space
                return prefixText + completedWord + " ";
            }

        } catch (IOException e) {
            // Fallback safely if directory reading fails (e.g., permission issues)
            return currentInput;
        }

        // Return unchanged if there are 0 or multiple matches
        return currentInput;
    }
}