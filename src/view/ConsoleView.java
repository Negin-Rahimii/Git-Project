package view;

import datastructures.MyArrayList;
import exceptions.InvalidInputException;
import exceptions.VcsException;
import service.BranchService;
import service.CommitService;
import service.HistoryService;
import service.MergeService;
import service.PullRequestService;
import service.RemoteService;
import service.RepositoryService;
import service.WorkspaceService;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class ConsoleView {
    private final RepositoryService repositoryService;
    private final WorkspaceService workspaceService;
    private final CommitService commitService;
    private final HistoryService historyService;
    private final BranchService branchService;
    private final MergeService mergeService;
    private final RemoteService remoteService;
    private final PullRequestService pullRequestService;
    private final BufferedReader reader;

    public ConsoleView(RepositoryService repositoryService,
                       WorkspaceService workspaceService,
                       CommitService commitService,
                       HistoryService historyService,
                       BranchService branchService,
                       MergeService mergeService,
                       RemoteService remoteService,
                       PullRequestService pullRequestService) {
        this.repositoryService = repositoryService;
        this.workspaceService = workspaceService;
        this.commitService = commitService;
        this.historyService = historyService;
        this.branchService = branchService;
        this.mergeService = mergeService;
        this.remoteService = remoteService;
        this.pullRequestService = pullRequestService;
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
            case "rm":
                requireArgs(tokens, 3, "git rm <file_path>");
                System.out.println(workspaceService.rm(tokens.get(2)));
                break;
            case "ls-files":
                requireArgs(tokens, 2, "git ls-files");
                System.out.println(workspaceService.lsFiles());
                break;
            case "status":
                requireArgs(tokens, 2, "git status");
                System.out.println(workspaceService.status());
                break;
            case "restore":
                executeRestore(tokens);
                break;
            case "commit":
                requireArgs(tokens, 4, "git commit -m \"<message>\"");
                if (!tokens.get(2).equals("-m")) {
                    throw new InvalidInputException("Usage: git commit -m \"<message>\"");
                }
                System.out.println(commitService.commit(tokens.get(3)));
                break;
            case "log":
                requireArgs(tokens, 2, "git log");
                System.out.println(historyService.log());
                break;
            case "show":
                requireArgs(tokens, 3, "git show <commit_id>");
                System.out.println(historyService.show(tokens.get(2)));
                break;
            case "search":
                requireArgs(tokens, 3, "git search \"<keyword>\"");
                System.out.println(historyService.search(tokens.get(2)));
                break;
            case "branch":
                if (tokens.size() == 2) {
                    System.out.println(branchService.listBranches());
                } else if (tokens.size() == 3) {
                    System.out.println(branchService.createBranch(tokens.get(2)));
                } else {
                    throw new InvalidInputException("Usage: git branch [<branch_name>]");
                }
                break;
            case "checkout":
                requireArgs(tokens, 3, "git checkout <branch_name | commit_id>");
                System.out.println(branchService.checkout(tokens.get(2)));
                break;
            case "merge":
                requireArgs(tokens, 3, "git merge <source_branch> | git merge --abort");
                if (tokens.get(2).equals("--abort")) {
                    System.out.println(mergeService.abort());
                } else {
                    System.out.println(mergeService.merge(tokens.get(2)));
                }
                break;
            case "conflict":
                executeConflict(tokens);
                break;
            case "revert":
                requireArgs(tokens, 3, "git revert <commit_id>");
                System.out.println(commitService.revert(tokens.get(2)));
                break;
            case "remote":
                requireArgs(tokens, 3, "git remote <remote_path>");
                System.out.println(remoteService.remote(tokens.get(2)));
                break;
            case "clone":
                requireArgs(tokens, 4, "git clone <remote_path> <local_path>");
                System.out.println(remoteService.clone(tokens.get(2), tokens.get(3)));
                break;
            case "push":
                requireArgs(tokens, 3, "git push <branch_name>");
                System.out.println(remoteService.push(tokens.get(2)));
                break;
            case "pull":
                requireArgs(tokens, 3, "git pull <branch_name>");
                System.out.println(remoteService.pull(tokens.get(2)));
                break;
            case "pull-request":
            case "request-pull":
                executePullRequest(tokens);
                break;
            default:
                throw new InvalidInputException("Unknown command: " + command);
        }
    }

    private void executeRestore(MyArrayList<String> tokens) {
        String usage = "git restore [--staged] <file_path>";
        if (tokens.size() == 3) {
            System.out.println(workspaceService.restore(tokens.get(2), false));
        } else if (tokens.size() == 4 && tokens.get(2).equals("--staged")) {
            System.out.println(workspaceService.restore(tokens.get(3), true));
        } else {
            throw new InvalidInputException("Usage: " + usage);
        }
    }

    private void executeConflict(MyArrayList<String> tokens) {
        String usage = "git conflict resolve <file_path> --use <ours | theirs | manual>";
        if (tokens.size() != 6 || !tokens.get(2).equals("resolve") || !tokens.get(4).equals("--use")) {
            throw new InvalidInputException("Usage: " + usage);
        }
        System.out.println(mergeService.resolve(tokens.get(3), tokens.get(5)));
    }

    private void executePullRequest(MyArrayList<String> tokens) {
        String usage = "git pull-request <source> <target> -m \"<title>\" | --list | --reject <id> | --accept <id>";
        if (tokens.size() == 3 && tokens.get(2).equals("--list")) {
            System.out.println(pullRequestService.list());
        } else if (tokens.size() == 4 && tokens.get(2).equals("--reject")) {
            System.out.println(pullRequestService.reject(tokens.get(3)));
        } else if (tokens.size() == 4 && tokens.get(2).equals("--accept")) {
            System.out.println(pullRequestService.accept(tokens.get(3)));
        } else if (tokens.size() == 6 && tokens.get(4).equals("-m")) {
            System.out.println(pullRequestService.create(tokens.get(2), tokens.get(3), tokens.get(5)));
        } else {
            throw new InvalidInputException("Usage: " + usage);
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
        System.out.println("  git rm <file_path>");
        System.out.println("  git ls-files");
        System.out.println("  git status");
        System.out.println("  git commit -m \"<message>\"");
        System.out.println("  git restore [--staged] <file_path>");
        System.out.println("  git log");
        System.out.println("  git show <commit_id>");
        System.out.println("  git search \"<keyword>\"");
        System.out.println("  git branch [<branch_name>]");
        System.out.println("  git checkout <branch_name | commit_id>");
        System.out.println("  git merge <source_branch>");
        System.out.println("  git merge --abort");
        System.out.println("  git conflict resolve <file_path> --use <ours | theirs | manual>");
        System.out.println("  git revert <commit_id>");
        System.out.println("  git remote <remote_path>");
        System.out.println("  git clone <remote_path> <local_path>");
        System.out.println("  git push <branch_name>");
        System.out.println("  git pull <branch_name>");
        System.out.println("  git pull-request <source> <target> -m \"<title>\"");
        System.out.println("  git pull-request --list");
        System.out.println("  git pull-request --reject <id>");
        System.out.println("  git pull-request --accept <id>");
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