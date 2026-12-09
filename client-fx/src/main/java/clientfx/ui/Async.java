package clientfx.ui;

import clientfx.api.ApiException;
import javafx.application.Platform;

import java.net.ConnectException;
import java.net.http.HttpTimeoutException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Runs a network call on a background thread, then delivers the result on the JavaFX thread. */
public final class Async {
    private static final ExecutorService POOL = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "api-worker");
        t.setDaemon(true);                      // does not keep the JVM alive after the window closes
        return t;
    });

    private Async() {}

    public static <T> void run(Supplier<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        CompletableFuture.supplyAsync(work, POOL).whenComplete((result, error) ->
                Platform.runLater(() -> {
                    if (error != null) {
                        Throwable cause = (error instanceof CompletionException && error.getCause() != null)
                                ? error.getCause() : error;
                        onError.accept(cause);
                    } else {
                        onSuccess.accept(result);
                    }
                }));
    }

    public static String describe(Throwable t) {
        if (t instanceof ApiException api) {
            return "Server answered " + api.status() + ": " + api.getMessage();
        }
        Throwable root = t;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        if (root instanceof ConnectException || root instanceof HttpTimeoutException) {
            return "Cannot reach the server. Start the services: docker compose up -d --build rabbitmq exam-service grading-service";
        }
        return t.getClass().getSimpleName() + ": " + t.getMessage();
    }
}