import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ShellCompletion {

    /**
     * Processes the current command line input when the user hits TAB.
     * 
     * @param currentInput The full line typed by the user so far (e.g., "cat path/to/f")
     * @return The updated command line if a unique match is found, or the original input.
     */
    public static String handleTabCompletion(String currentInput) {
        if (currentInput == null) {
            return "";
        }

        // 1. Isolate the last argument/token the user is currently typing
        int lastSpaceIdx = currentInput.lastIndexOf(' ');
        String commandPrefix = (lastSpaceIdx == -1) ? "" : currentInput.substring(0, lastSpaceIdx + 1);
        String partialWord = (lastSpaceIdx == -1) ? currentInput : currentInput.substring(lastSpaceIdx + 1);

        String dirPathString;
        String filePrefix;

        // 2. Split the partial word at the last '/' character
        if (partialWord.contains("/")) {
            int lastSlashIdx = partialWord.lastIndexOf('/');
            // Everything up to and including the last '/' is the directory path
            dirPathString = partialWord.substring(0, lastSlashIdx + 1);
            // Everything after it is the prefix to match
            filePrefix = partialWord.substring(lastSlashIdx + 1);
        } else {
            // No slash means we search the current working directory
            dirPathString = "";
            filePrefix = partialWord;
        }

        // 3. Resolve the target directory path relative to the current working directory
        // If dirPathString is empty, default to "." (current directory)
        Path searchDir = Paths.get(dirPathString.isEmpty() ? "." : dirPathString);

        // If the directory doesn't exist or isn't a directory, we can't complete anything
        if (!Files.isDirectory(searchDir)) {
            return currentInput;
        }

        // 4. Find all files/folders inside the directory that start with the prefix
        try (Stream<Path> stream = Files.list(searchDir)) {
            List<String> matches = stream
                    .map(p -> p.getFileName().toString())
                    .filter(name -> name.startsWith(filePrefix))
                    .collect(Collectors.toList());

            // 5. If EXACTLY ONE entry matches, perform the completion
            if (matches.size() == 1) {
                String matchedName = matches.get(0);
                
                // Reconstruct the full replacement string preserving the user's path structure
                String completedWord = dirPathString + matchedName;
                
                // Return the full command line with the required trailing space
                return commandPrefix + completedWord + " ";
            }

        } catch (IOException e) {
            // If an I/O error occurs, fail gracefully and return the unchanged input
            return currentInput;
        }

        // Return unchanged input if there are 0 or multiple matches
        return currentInput;
    }
}