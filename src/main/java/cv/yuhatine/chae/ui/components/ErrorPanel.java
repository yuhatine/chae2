package cv.yuhatine.chae.ui.components;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import cv.yuhatine.chae.ui.support.Ui;

/** Safe, localized error state with an optional retry. */
public class ErrorPanel extends Div {

    public ErrorPanel(Throwable error, Runnable retry) {
        this(error, retry, false);
    }

    public ErrorPanel(Throwable error, Runnable retry, boolean compact) {
        if (compact) {
            addClassName("chae-error-compact");
        } else {
            addClassNames("state-panel", "chae-state-panel");
        }
        getElement().setAttribute("role", "alert");
        H2 title = new H2(Ui.errorTitle(error));
        title.addClassName("chae-state-title");
        Paragraph body = new Paragraph(Ui.errorBody(error));
        body.addClassName("chae-muted");
        add(title, body);
        Div actions = new Div();
        actions.addClassName("chae-state-actions");
        if (retry != null) {
            Button retryButton = new Button(Ui.tr("common.retry"), event -> retry.run());
            retryButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
            retryButton.addClassName("chae-button");
            actions.add(retryButton);
        }
        Anchor home = new Anchor("/", Ui.tr("errors.goHome"));
        home.addClassName("chae-text-link");
        actions.add(home);
        add(actions);
    }
}
