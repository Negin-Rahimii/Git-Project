package view;

import datastructures.MyArrayList;
import exceptions.*;
import service.*;
import java.io.*;


public class ConsoleView {
    private final RepositoryService repositoryService;
    private final WorkspaceService workspaceService;
    private final CommitService commitService;
    private final BufferedReader reader;
    public ConsoleView(RepositoryService repositoryService, WorkspaceService workspaceService, CommitService commitService) {
        this.repositoryService = repositoryService;
        this.workspaceService = workspaceService;
        this.commitService = commitService;
        this.reader = new BufferedReader(new InputStreamReader(System.in));
    }

    public void run() {
        System.out.println("mygit - type 'help' for commands, 'exit' to quit");
        while (true) {
            System.out.print("> ");
            String line = readLine();
            if (line == null) {
                break;
            }
            line = line.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.equals("exit")) {
                break;
            }
            handle(line);
        }
    }

    private void handle(String line) {
        try {
            execute(tokenize(line));
        } catch (VcsException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("Unexpected error: " + e.getMessage());
        }
    }

    private void execute(MyArrayList<String> tokens) {
        String first = tokens.get(0);
        if (first.equals("help")) {
            printHelp();
            return;
        }
        if (!first.equals("git") || tokens.size() < 2) {
            throw new InvalidInputException("Unknown command. Type 'help' to see the commands");
        }
        String command = tokens.get(1);
        switch (command) {
            case "init":
                requireArgs(tokens, 2, "git init");
                System.out.println(repositoryService.init());
                break;
            case "register":
                requireArgs(tokens, 4, "git register <name> <email>");
                System.out.println(repositoryService.register(tokens.get(2), tokens.get(3)));
                break;
            case "add":
                requireArgs(tokens, 3, "git add <path | .>");
                System.out.println(workspaceService.add(tokens.get(2)));
                break;
            case "status":
                requireArgs(tokens, 2, "git status");
                System.out.println(workspaceService.status());
                break;
            case "commit":
                requireArgs(tokens, 4, "git commit -m \"<message>\"");
                if (!tokens.get(2).equals("-m")) {
                    throw new InvalidInputException("Usage: git commit -m \"<message>\"");
                }
                System.out.println(commitService.commit(tokens.get(3)));
                break;
            default:
                throw new InvalidInputException("Unknown command: " + command);
        }
    }

    private void requireArgs(MyArrayList<String> tokens, int expected, String usage) {
        if (tokens.size() != expected) {
            throw new InvalidInputException("Usage: " + usage);
        }
    }

    private MyArrayList<String> tokenize(String line) {
        MyArrayList<String> tokens = new MyArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        boolean hasToken = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
                hasToken = true;
            } else if (c == ' ' && !inQuotes) {
                if (hasToken) {
                    tokens.add(current.toString());
                    current.setLength(0);
                    hasToken = false;
                }
            } else {
                current.append(c);
                hasToken = true;
            }
        }
        if (inQuotes) {
            throw new InvalidInputException("Unclosed quote in command");
        }
        if (hasToken) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    private void printHelp() {
        System.out.println("Commands:");
        System.out.println("  git init");
        System.out.println("  git register <name> <email>");
        System.out.println("  git add <path | .>");
        System.out.println("  git status");
        System.out.println("  git commit -m \"<message>\"");
        System.out.println("  help");
        System.out.println("  exit");
    }

    private String readLine() {
        try {
            return reader.readLine();
        } catch (IOException e) {
            return null;
        }
    }
}