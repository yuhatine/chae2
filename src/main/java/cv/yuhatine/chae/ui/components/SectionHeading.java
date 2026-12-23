package cv.yuhatine.chae.ui.components;

import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;

/** Editorial section heading with an optional action link. */
public class SectionHeading extends Div {

    public SectionHeading(String title, String kicker, String actionHref, String actionLabel) {
        addClassName("section-heading");
        Div text = new Div();
        text.addClassName("section-heading-text");
        if (kicker != null && !kicker.isEmpty()) {
            Paragraph label = new Paragraph(kicker);
            label.addClassName("section-kicker");
            text.add(label);
        }
        H2 heading = new H2(title);
        heading.addClassName("section-title");
        text.add(heading);
        add(text);
        if (actionHref != null && actionLabel != null) {
            Anchor action = new Anchor(actionHref, actionLabel);
            action.addClassName("chae-text-link");
            add(action);
        }
    }
}
