import algorithms.DiffEngine;
import algorithms.Hasher;
import service.BranchService;
import service.CommitResolver;
import service.CommitService;
import service.HistoryService;
import service.MergeService;
import service.PullRequestService;
import service.RemoteService;
import service.RepositoryContext;
import service.RepositoryService;
import service.WorkspaceService;
import storage.RepositoryStorageFactory;
import storage.RepositoryStoreFactory;
import view.ConsoleView;

public class Main {
    public static void main(String[] args) {
        String rootPath = args.length > 0 ? args[0] : ".";
        RepositoryStoreFactory factory = new RepositoryStorageFactory();
        String absolute = factory.absolutePath(rootPath);

        RepositoryContext context = new RepositoryContext(factory, absolute);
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
        RemoteService remoteService = new RemoteService(context, workspaceService);
        PullRequestService pullRequestService = new PullRequestService(context);

        new ConsoleView(repositoryService, workspaceService, commitService, historyService,
                branchService, mergeService, remoteService, pullRequestService).run();
    }
}