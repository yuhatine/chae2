package cv.yuhatine.chae.ui.support;

import com.vaadin.flow.server.communication.IndexHtmlRequestListener;
import com.vaadin.flow.server.communication.IndexHtmlResponse;
import jakarta.servlet.http.Cookie;

/** Sets the html element language on the initial Vaadin HTML response from the locale cookie. */
public class UiIndexHtmlListener implements IndexHtmlRequestListener {

    @Override
    public void modifyIndexHtmlResponse(IndexHtmlResponse response) {
        String cookieValue = null;
        Cookie[] cookies = response.getVaadinRequest().getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (Locales.COOKIE.equals(cookie.getName())) {
                    cookieValue = cookie.getValue();
                    break;
                }
            }
        }
        String tag = Locales.negotiate(cookieValue, response.getVaadinRequest().getHeader("Accept-Language"));
        org.jsoup.nodes.Element html = response.getDocument().selectFirst("html");
        if (html == null) {
            html = response.getDocument().appendElement("html");
        }
        html.attr("lang", tag);
    }
}
