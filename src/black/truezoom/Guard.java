package black.truezoom;

import java.lang.System.Logger.Level;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Keeps a bug in True Zoom's server code from crashing the game. Graft turns anything a listener throws into a crash,
 * and a sword's hit hook is no safer. A guarded piece of code catches what it throws and carries on; the next call runs it
 * as usual. The first failure of each is logged in full, and later ones aren't, so a fault that repeats every tick
 * doesn't flood the log.
 */
final class Guard {
	private static final System.Logger LOG = System.getLogger("truezoom");
	private static final Set<String> LOGGED = ConcurrentHashMap.newKeySet();

	private Guard() {}

	/** {@code listener}, guarded; {@code what} names it in the log, such as "server tick". */
	static <E> Consumer<E> listener(String what, Consumer<? super E> listener) {
		return event -> run(what, () -> listener.accept(event));
	}

	/** Runs {@code action}, catching what it throws; {@code what} names it in the log. */
	static void run(String what, Runnable action) {
		try {
			action.run();
		} catch (RuntimeException e) {
			if (LOGGED.add(what)) {
				LOG.log(Level.ERROR, "True Zoom failed in its " + what + ". The game carries on, and further failures there are not logged", e);
			}
		}
	}
}
