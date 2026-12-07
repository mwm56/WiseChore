package com.wisechore;

import com.wisechore.repositories.ChoreRepository;
import com.wisechore.repositories.FileChoreRepository;
import com.wisechore.services.ChoreService;
import com.wisechore.services.ChoreValidator;
import com.wisechore.services.FairnessService;
import com.wisechore.services.OverdueService;
import com.wisechore.services.RotationService;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Composition root for the web version. Same services and data files as Main.
 *
 * Optional argument: a folder for the data files (default: ./data).
 */
public class WebMain {

    private static final int PORT = 8080;

    public static void main(String[] args) throws IOException {
        Path dataDir = Path.of(args.length > 0 ? args[0] : "data");
        ChoreRepository repository = new FileChoreRepository(dataDir);

        WebApp app = new WebApp(
                new ChoreService(repository, new ChoreValidator()),
                new RotationService(repository),
                new OverdueService(repository),
                new FairnessService(repository),
                PORT);
        app.start();
    }
}