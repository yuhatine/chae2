package cv.yuhatine.chae.ui.views;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.ErrorParameter;
import com.vaadin.flow.router.HasErrorParameter;
import com.vaadin.flow.router.NotFoundException;
import com.vaadin.flow.router.Route;
import cv.yuhatine.chae.ui.MainLayout;
import cv.yuhatine.chae.ui.components.EmptyPanel;
import cv.yuhatine.chae.ui.support.Dom;
import cv.yuhatine.chae.ui.support.Ui;
import jakarta.servlet.http.HttpServletResponse;

/** Custom not-found page rendered for unknown application routes. */
@Route("not-found")
public class NotFoundView extends MainLayout implements HasErrorParameter<NotFoundException> {

    @Override
    public int setErrorParameter(BeforeEnterEvent event, ErrorParameter<NotFoundException> parameter) {
        return HttpServletResponse.SC_NOT_FOUND;
    }

    @Override
    protected Component buildContent() {
        Div container = Dom.div("container-content", "chae-page");
        container.add(new EmptyPanel(Ui.tr("errors.notFoundTitle"), Ui.tr("errors.notFoundBody"),
                "/", Ui.tr("errors.goHome")));
        return container;
    }
}
