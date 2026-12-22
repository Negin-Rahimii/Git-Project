package algorithms;

public class DiffEngine {
    private static final String OURS_MARKER = "<<<<<<< ours";
    private static final String SEPARATOR = "=======";
    private static final String THEIRS_MARKER = ">>>>>>> theirs";
    public String conflictContent(String ours, String theirs) {
        StringBuilder sb = new StringBuilder();
        sb.append(OURS_MARKER).append('\n');
        appendBlock(sb, ours);
        sb.append(SEPARATOR).append('\n');
        appendBlock(sb, theirs);
        sb.append(THEIRS_MARKER).append('\n');
        return sb.toString();
    }

    public boolean hasConflictMarkers(String text) {
        String[] lines = text.split("\n", -1);
        for (String raw : lines) {
            String line = raw.endsWith("\r") ? raw.substring(0, raw.length() - 1) : raw;
            if (line.startsWith("<<<<<<<") || line.startsWith(">>>>>>>") || line.equals(SEPARATOR)) {
                return true;
            }
        }
        return false;
    }

    private void appendBlock(StringBuilder sb, String content) {
        if (content == null || content.isEmpty()) {
            return;
        }
        sb.append(content);
        if (!content.endsWith("\n")) {
            sb.append('\n');
        }
    }
}