import service.RepositoryContext;
import service.RepositoryService;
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
        RepositoryService repositoryService = new RepositoryService(context);

        new ConsoleView(repositoryService).run();
    }
}
