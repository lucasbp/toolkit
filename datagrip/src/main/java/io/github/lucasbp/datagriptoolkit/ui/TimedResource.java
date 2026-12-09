package io.github.lucasbp.datagriptoolkit.ui;

import java.util.concurrent.*;

final class TimedResource {
    private TimedResource() {}

    static <T extends AutoCloseable> T open(Callable<T> create, Runnable cancel, Executor executor, long timeout, TimeUnit unit) throws Exception {
        var future = CompletableFuture.supplyAsync(() -> {
            try { return create.call(); }
            catch (Exception problem) { throw new CompletionException(problem); }
        }, executor);
        try { return future.get(timeout, unit); }
        catch (TimeoutException | InterruptedException problem) {
            cancel.run();
            future.thenAcceptAsync(resource -> { try { resource.close(); } catch (Exception ignored) {} }, executor);
            throw problem;
        } catch (ExecutionException problem) {
            var cause = problem.getCause();
            while (cause instanceof CompletionException && cause.getCause() != null) cause = cause.getCause();
            if (cause instanceof Exception error) throw error;
            if (cause instanceof Error error) throw error;
            throw problem;
        }
    }
}
