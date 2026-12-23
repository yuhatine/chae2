package cv.yuhatine.chae.proxy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cv.yuhatine.chae.infrastructure.proxy.ProxyEndpoint;
import cv.yuhatine.chae.infrastructure.proxy.ProxyLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProxyLoaderTest {

    @Test
    void parsesSupportedFormats() {
        ProxyEndpoint url = ProxyLoader.parseLine("http://user:p%40ss@Proxy.Example:8080", 1);
        assertThat(url.scheme()).isEqualTo(ProxyEndpoint.Scheme.HTTP);
        assertThat(url.host()).isEqualTo("proxy.example");
        assertThat(url.port()).isEqualTo(8080);
        assertThat(url.username()).isEqualTo("user");
        assertThat(url.password()).isEqualTo("p@ss");
        assertThat(url.redacted()).doesNotContain("p@ss").doesNotContain("user");

        ProxyEndpoint socks = ProxyLoader.parseLine("socks5://u:p@127.0.0.1:1080", 2);
        assertThat(socks.scheme()).isEqualTo(ProxyEndpoint.Scheme.SOCKS5);
        assertThat(socks.username()).isEqualTo("u");

        ProxyEndpoint legacy = ProxyLoader.parseLine("proxy.example:3128:user:secret", 3);
        assertThat(legacy.scheme()).isEqualTo(ProxyEndpoint.Scheme.HTTP);
        assertThat(legacy.username()).isEqualTo("user");
        assertThat(legacy.password()).isEqualTo("secret");

        ProxyEndpoint withColons = ProxyLoader.parseLine("proxy.example:3128:user:sec:ret", 4);
        assertThat(withColons.password()).isEqualTo("sec:ret");

        ProxyEndpoint plain = ProxyLoader.parseLine("10.0.0.1:8080", 5);
        assertThat(plain.username()).isNull();
        assertThat(ProxyLoader.parseLine("", 6)).isNull();
        assertThat(ProxyLoader.parseLine("# comment", 7)).isNull();
        assertThat(ProxyLoader.parseLine("; comment", 8)).isNull();
    }

    @Test
    void rejectsInvalidLinesWithoutLeakingCredentials() {
        assertThatThrownBy(() -> ProxyLoader.parseLine("ftp://user:secret@host:21", 9))
                .isInstanceOf(ProxyLoader.ProxyFormatException.class)
                .hasMessageContaining("line 9")
                .hasMessageNotContaining("secret");
        assertThatThrownBy(() -> ProxyLoader.parseLine("host:99999:user:secret", 10))
                .hasMessageContaining("line 10")
                .hasMessageNotContaining("secret");
        assertThatThrownBy(() -> ProxyLoader.parseLine("hostonly", 11))
                .isInstanceOf(ProxyLoader.ProxyFormatException.class);
    }

    @Test
    void lenientLoadingSkipsBadLines(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("proxies.txt");
        Files.writeString(file, """
                # comment
                http://user:secret@127.0.0.1:8080
                bad line
                127.0.0.1:3128
                """);
        ProxyLoader.LoadResult result = ProxyLoader.load(file, ProxyLoader.Policy.LENIENT);
        assertThat(result.endpoints()).hasSize(2);
        assertThat(result.diagnostics()).hasSize(1);
        assertThat(ProxyLoader.redactedDiagnostics(result.diagnostics()))
                .contains("line 3")
                .doesNotContain("secret");
        assertThatThrownBy(() -> ProxyLoader.load(file, ProxyLoader.Policy.STRICT))
                .isInstanceOf(ProxyLoader.ProxyFormatException.class);
    }

    @Test
    void missingFileIsReported(@TempDir Path dir) {
        assertThatThrownBy(() -> ProxyLoader.load(dir.resolve("missing.txt"), ProxyLoader.Policy.LENIENT))
                .isInstanceOf(ProxyLoader.ProxyFormatException.class)
                .hasMessageContaining("not found");
    }
}
