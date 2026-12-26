package sers.ui.look;

import java.sql.SQLException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.SwingWorker;

import sers.service.RuleException;

/** Does slow things in the background, so the window never freezes. */
public final class Work {

	private Work() {
	}

	/** The button shows a turning circle until the work is done. Then it continues with the result, or says what went wrong. */
	public static <T> void run(FlatButton button, String busy, Problem problem, Callable<T> work, Consumer<T> then) {
		problem.clear();
		button.busy(busy);
		new SwingWorker<T, Void>() {
			@Override
			protected T doInBackground() throws Exception {
				return work.call();
			}

			@Override
			protected void done() {
				button.ready();
				try {
					then.accept(get());
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				} catch (ExecutionException e) {
					problem.say(explain(e.getCause()));
				}
			}
		}.execute();
	}

	private static String explain(Throwable cause) {
		if (cause instanceof RuleException rule) {
			return rule.getMessage();
		}
		if (cause instanceof SQLException sql) {
			return Problems.explain(sql);
		}
		cause.printStackTrace();
		return "Something went wrong. Please try again.";
	}
}
