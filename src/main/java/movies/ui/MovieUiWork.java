package movies.ui;

import movies.ui.components.UiSupport;

import javax.swing.JComponent;
import javax.swing.SwingWorker;
import java.awt.Cursor;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Runs database work for the movie browsing and selection screens off the Swing event thread. */
final class MovieUiWork {

    private MovieUiWork() {
    }

    static <T> void run(JComponent panel, Supplier<T> work, Consumer<T> onResult) {
        panel.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return work.get();
            }

            @Override
            protected void done() {
                panel.setCursor(Cursor.getDefaultCursor());
                try {
                    onResult.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    UiSupport.showError(panel, new IllegalStateException("The request was interrupted.", e));
                    onResult.accept(null);
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    RuntimeException error = cause instanceof RuntimeException runtime
                            ? runtime : new IllegalStateException("The request failed.", cause);
                    UiSupport.showError(panel, error);
                    onResult.accept(null);
                }
            }
        }.execute();
    }
}
