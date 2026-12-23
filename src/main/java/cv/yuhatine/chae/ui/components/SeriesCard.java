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

/** Cover, title and metadata for one comic. */
public class SeriesCard extends Div {

    public SeriesCard(Series series, Integer position, boolean showDescription) {
        addClassName("series-card");
        Anchor link = new Anchor("/series/" + series.id());
        link.addClassName("series-card-link");
        Div cover = Dom.cover(series.cover(), series.title(),
                Ui.fmt("a11y.coverOf", java.util.Map.of("title", series.title())), false);
        link.add(cover);
        if (position != null) {
            cover.add(Dom.span(Integer.toString(position), "series-position"));
        }
        H3 title = new H3(series.title());
        title.addClassName("series-card-title");
        link.add(title);
        add(link);
        List<String> meta = new ArrayList<>();
        if (series.format() != null) {
            meta.add(series.format());
        }
        if (series.status() != null) {
            meta.add(series.status());
        }
        String metaText = String.join(" · ", meta);
        if (series.latestChapter() != null && series.latestChapter().number() != null) {
            String chapter = Ui.chapterLabel(series.latestChapter().number());
            metaText = metaText.isEmpty() ? chapter : metaText + " · " + chapter;
        }
        Paragraph info = new Paragraph(metaText.isEmpty() ? Ui.tr("series.details") : metaText);
        info.addClassName("series-card-meta");
        add(info);
        if (showDescription && series.description() != null) {
            Paragraph description = new Paragraph(series.description());
            description.addClassName("series-card-description");
            add(description);
        }
    }
}
