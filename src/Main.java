import algorithms.DiffEngine;
import algorithms.Hasher;
import service.BranchService;
import service.CommitResolver;
import service.CommitService;
import service.HistoryService;
import service.MergeService;
import service.RepositoryContext;
import service.RepositoryService;
import service.WorkspaceService;
import storage.RepositoryStorage;
import storage.RepositoryStore;
import view.ConsoleView;

import java.nio.file.Paths;

public class Main {
    public static void main(String[] args) {
        String rootPath = args.length > 0 ? args[0] : ".";
        String absolute = Paths.get(rootPath).toAbsolutePath().normalize().toString();

        RepositoryStore store = new RepositoryStorage(absolute);
        RepositoryContext context = new RepositoryContext(store, absolute);
        Hasher hasher = new Hasher();
        DiffEngine diffEngine = new DiffEngine();
        CommitResolver resolver = new CommitResolver();

        RepositoryService repositoryService = new RepositoryService(context);
        WorkspaceService workspaceService = new WorkspaceService(context, hasher);
        CommitService commitService = new CommitService(context, hasher, workspaceService, resolver);
        HistoryService historyService = new HistoryService(context, resolver);
        BranchService branchService = new BranchService(context, workspaceService, resolver);
        MergeService mergeService = new MergeService(context, hasher, diffEngine,
                workspaceService, commitService);

        new ConsoleView(repositoryService, workspaceService, commitService,
                historyService, branchService, mergeService).run();
    }
}