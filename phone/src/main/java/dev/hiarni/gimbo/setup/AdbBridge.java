package dev.hiarni.gimbo.setup;

import dadb.AdbConnection;
import dadb.AdbException;
import dadb.AdbKeyPair;
import dadb.AdbStream;
import java.net.Socket;

// Java-Brücke zu dadb.AdbConnection: für Kotlin ist die Klasse „internal“, für Java öffentlich.
// So lässt sich der Socket selbst öffnen (begrenzte Wartezeit aufs „Zulassen“, kein stilles Neuverbinden, siehe TvAdb).
final class AdbBridge {
    private AdbBridge() {}

    static AutoCloseable connect(Socket socket, AdbKeyPair keys) {
        return AdbConnection.Companion.connect(socket, keys, 10_000L);
    }

    static AdbStream open(AutoCloseable connection, String destination) throws AdbException {
        return ((AdbConnection) connection).open(destination);
    }

    static boolean supportsFeature(AutoCloseable connection, String feature) {
        return ((AdbConnection) connection).supportsFeature(feature);
    }
}
