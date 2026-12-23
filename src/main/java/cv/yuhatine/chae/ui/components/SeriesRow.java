package cv.yuhatine.chae.ui.components;

import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import cv.yuhatine.chae.domain.Series;
import cv.yuhatine.chae.ui.support.Dom;
import cv.yuhatine.chae.ui.support.Ui;
import java.util.ArrayList;
import java.util.List;

/** Compact horizontal series row used by hero side lists and latest updates. */
public class SeriesRow extends Div {

    public SeriesRow(Series series) {
        addClassName("series-row");
        Anchor link = new Anchor("/series/" + series.id());
        link.addClassName("series-row-link");
        link.add(Dom.cover(series.cover(), series.title(),
                Ui.fmt("a11y.coverOf", java.util.Map.of("title", series.title())), false, "series-row-cover"));
        Div body = new Div();
        body.addClassName("series-row-body");
        H3 title = new H3(series.title());
        title.addClassName("series-row-title");
        body.add(title);
        List<String> meta = new ArrayList<>();
        if (series.format() != null) {
            meta.add(series.format());
        }
        if (series.status() != null) {
            meta.add(series.status());
        }
        if (series.latestChapter() != null && series.latestChapter().number() != null) {
            meta.add(Ui.chapterLabel(series.latestChapter().number()));
        }
        Paragraph info = new Paragraph(String.join(" · ", meta));
        info.addClassName("series-row-meta");
        body.add(info);
        link.add(body);
        add(link);
    }
}
