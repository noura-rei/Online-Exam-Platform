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
        t.setDaemon(true);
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
            String detail = (api.getMessage() == null || api.getMessage().isBlank()) ? "" : " " + api.getMessage();
            return switch (api.status()) {
                case 401 -> "Authentication required (HTTP 401). Please provide a valid session token and try again.";
                case 403 -> "Access denied (HTTP 403). Your current role is not authorized for this action.";
                case 404 -> detail.isBlank()
                        ? "Requested resource was not found (HTTP 404)."
                        : "Requested resource was not found (HTTP 404)." + detail;                case 409 -> "Operation rejected (HTTP 409)." + detail;
                default -> "Service error (HTTP " + api.status() + ")." + detail;
            };
        }
        Throwable root = t;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        if (root instanceof ConnectException || root instanceof HttpTimeoutException) {
            return "Unable to reach the assessment gateway. Verify that the backend services are running on port 8080.";
        }
        return t.getClass().getSimpleName() + ": " + t.getMessage();
    }
}