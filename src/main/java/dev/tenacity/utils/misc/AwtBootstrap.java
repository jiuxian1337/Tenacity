package dev.tenacity.utils.misc;

import java.awt.GraphicsEnvironment;
import java.util.Locale;

public final class AwtBootstrap {
    private AwtBootstrap() {
    }

    public static void initialize() {
        if (!isMacOs() || GraphicsEnvironment.isHeadless() || startedOnFirstThread()) {
            return;
        }
        GraphicsEnvironment.getLocalGraphicsEnvironment();
    }

    private static boolean isMacOs() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
    }

    private static boolean startedOnFirstThread() {
        return System.getenv("JAVA_STARTED_ON_FIRST_THREAD_" + ProcessHandle.current().pid()) != null;
    }
}
