package algorithms;

import datastructures.MyArrayList;
import exceptions.HashingException;
import java.nio.charset.StandardCharsets;
import java.security.*;

public class Hasher {
    private static final String TYPE_BLOB = "blob";
    private static final String TYPE_COMMIT = "commit";
    private static final char[] HEX = "0123456789abcdef".toCharArray();
    public String hashBlob(byte[] content) {
        return hash(TYPE_BLOB, content);
    }

    public String hashCommit(String parentHash, MyArrayList<String> sortedFileEntries, String author, long timestamp, String message) {
        StringBuilder sb = new StringBuilder();
        sb.append("parent ").append(parentHash == null ? "" : parentHash).append('\n');
        for (int i = 0; i < sortedFileEntries.size(); i++) {
            sb.append("file ").append(sortedFileEntries.get(i)).append('\n');
        }
        sb.append("author ").append(author).append('\n');
        sb.append("timestamp ").append(timestamp).append('\n');
        sb.append("message ").append(message).append('\n');
        return hash(TYPE_COMMIT, sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    private String hash(String type, byte[] content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] header = (type + " " + content.length + "\0").getBytes(StandardCharsets.UTF_8);
            digest.update(header);
            digest.update(content);
            return toHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new HashingException("SHA-1 algorithm is not available");
        }
    }

    private String toHex(byte[] bytes) {
        char[] chars = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xff;
            chars[i * 2] = HEX[v >>> 4];
            chars[i * 2 + 1] = HEX[v & 0x0f];
        }
        return new String(chars);
    }
}