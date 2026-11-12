package snownee.jade.test;

/**
 * Bootstrap for development-only demos. This class is excluded from production jars, so it must
 * only be loaded reflectively by name from production code.
 */
public final class DemoBootstrap {
	private DemoBootstrap() {
	}

	public static void registerCommon() {
		DemoFluids.register();
	}

	public static void registerClient() {
		DemoFluidsClient.register();
	}
}
