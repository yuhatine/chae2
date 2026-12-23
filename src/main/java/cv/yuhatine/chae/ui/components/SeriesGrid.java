package cv.yuhatine.chae.ui.components;

import com.vaadin.flow.component.html.Div;
import cv.yuhatine.chae.domain.Series;
import cv.yuhatine.chae.ui.support.Dom;
import java.util.List;

/** Responsive grid of series cards. */
public final class SeriesGrid {

    private SeriesGrid() {
    }

    public static Div of(List<Series> items, int limit) {
        Div grid = Dom.div("series-grid");
        if (items == null) {
            return grid;
        }
        int count = 0;
        for (Series series : items) {
            if (count >= limit) {
                break;
            }
            grid.add(new SeriesCard(series, null, false));
            count++;
        }
        return grid;
    }
}
