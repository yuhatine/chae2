package cv.yuhatine.chae.ui.components;

import com.vaadin.flow.component.html.Div;
import cv.yuhatine.chae.ui.support.Dom;

/** Editorial page heading with a short description. */
public class PageHeader extends Div {

    public PageHeader(String title, String description) {
        addClassName("chae-page-header");
        add(Dom.h1(title, "page-title"));
        if (description != null && !description.isEmpty()) {
            add(Dom.p(description, "chae-muted", "chae-page-description"));
        }
    }
}
