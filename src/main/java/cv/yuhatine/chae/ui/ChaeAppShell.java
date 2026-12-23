package cv.yuhatine.chae.ui;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Inline;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.shared.communication.PushMode;
import com.vaadin.flow.shared.ui.Transport;

/** Vaadin application shell: stylesheet, pre-paint theme script and server push. */
@StyleSheet("/chae/chae.css")
@Inline("META-INF/resources/chae/theme-init.js")
@Push(value = PushMode.AUTOMATIC, transport = Transport.WEBSOCKET_XHR)
public class ChaeAppShell implements AppShellConfigurator {
}
