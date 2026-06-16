import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        // Your shell main loop goes here
        // For now, the focus is on the completion handler
        System.out.println("Shell starting...");
    }

    public static class ShellCompletionHandler {

        public String handleTabCompletion(String currentInput) {
            // Get all possible matches for the current input
            List<String> matches = getCompletions(currentInput);

            if (matches == null || matches.isEmpty()) {
                // Leave the input unchanged and return it exactly as it was
                return currentInput;
            }

            if (matches.size() == 1) {
                // Single match - use it
                String completion = matches.get(0);
                return replaceLastToken(currentInput, completion);
            } else {
                // Multiple matches - for now return the common prefix (you can enhance later)
                String commonPrefix = findCommonPrefix(matches);
                return replaceLastToken(currentInput, commonPrefix);
            }
        }

        /**
         * Your main completion logic - searches files/directories
         */
        private List<String> getCompletions(String prefix) {
            List<String> completions = new ArrayList<>();

            // Handle paths with directory part
            int lastSlashIndex = prefix.lastIndexOf('/');
            String dirPath = ".";
            String filePrefix = prefix;

            if (lastSlashIndex >= 0) {
                dirPath = prefix.substring(0, lastSlashIndex + 1);
                filePrefix = prefix.substring(lastSlashIndex + 1);
            }

            File dir = new File(dirPath);
            if (!dir.exists() || !dir.isDirectory()) {
                return completions;
            }

            File[] files = dir.listFiles();
            if (files == null) return completions;

            for (File file : files) {
                String name = file.getName();
                if (name.startsWith(filePrefix) && !name.equals(".") && !name.equals("..")) {
                    String fullPath = dirPath.equals(".") ? name : dirPath + name;

                    // === DIRECTORY NAME COMPLETION ===
                    if (file.isDirectory()) {
                        completions.add(fullPath + "/");   // Append trailing / with NO space
                    } else {
                        completions.add(fullPath);
                    }
                }
            }

            return completions;
        }

        /**
         * Replaces the last token in currentInput with the completed version
         */
        private String replaceLastToken(String currentInput, String completion) {
            int lastSpace = currentInput.lastIndexOf(' ');
            if (lastSpace == -1) {
                // No spaces - whole input is the token
                return completion;
            } else {
                // Replace only the last token
                return currentInput.substring(0, lastSpace + 1) + completion;
            }
        }

        /**
         * Finds common prefix of all matches (for multiple matches case)
         */
        private String findCommonPrefix(List<String> matches) {
            if (matches.isEmpty()) return "";
            String prefix = matches.get(0);
            for (String s : matches) {
                int minLen = Math.min(prefix.length(), s.length());
                int i = 0;
                while (i < minLen && prefix.charAt(i) == s.charAt(i)) {
                    i++;
                }
                prefix = prefix.substring(0, i);
                if (prefix.isEmpty()) break;
            }
            return prefix;
        }
    }
}