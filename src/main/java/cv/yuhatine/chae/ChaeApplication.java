package cv.yuhatine.chae;

import cv.yuhatine.chae.config.ChaeProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(ChaeProperties.class)
public class ChaeApplication {

    public static void main(String[] args) {
        applyListenAddr();
        SpringApplication.run(ChaeApplication.class, args);
    }

    /**
     * Keeps the legacy LISTEN_ADDR contract (":8080" or "127.0.0.1:8080").
     * Explicit server.port/server.address or PORT wins when set.
     */
    private static void applyListenAddr() {
        String listen = System.getenv("LISTEN_ADDR");
        if (listen == null || listen.isBlank()) {
            return;
        }
        String value = listen.trim();
        int colon = value.lastIndexOf(':');
        String host = colon >= 0 ? value.substring(0, colon) : "";
        String port = colon >= 0 ? value.substring(colon + 1) : value;
        if (!port.isEmpty() && System.getenv("PORT") == null && System.getProperty("server.port") == null) {
            System.setProperty("server.port", port);
        }
        if (!host.isEmpty()
                && System.getenv("LISTEN_ADDR_IP") == null
                && System.getProperty("server.address") == null) {
            String address = host.startsWith("[") && host.endsWith("]")
                    ? host.substring(1, host.length() - 1)
                    : host;
            System.setProperty("server.address", address);
        }
    }
}
