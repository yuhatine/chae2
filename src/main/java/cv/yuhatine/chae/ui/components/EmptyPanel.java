package cv.yuhatine.chae.ui.components;

import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;

/** Localized empty state, optionally with one action. */
public class EmptyPanel extends Div {

    public EmptyPanel(String title, String body, String actionHref, String actionLabel) {
        addClassNames("state-panel", "chae-state-panel", "chae-empty-panel");
        H2 heading = new H2(title);
        heading.addClassName("chae-state-title");
        Paragraph paragraph = new Paragraph(body);
        paragraph.addClassName("chae-muted");
        add(heading, paragraph);
        if (actionHref != null && actionLabel != null) {
            Anchor action = new Anchor(actionHref, actionLabel);
            action.addClassName("chae-primary-link");
            add(action);
        }
    }
}
