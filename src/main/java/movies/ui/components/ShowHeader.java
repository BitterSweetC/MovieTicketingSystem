package movies.ui.components;

import movies.entity.vo.ShowtimeVO;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

// The header of the seat, parking and admission screens: which show or double feature is being booked.
public final class ShowHeader {

    private ShowHeader() {
    }

    public static JPanel of(ShowtimeVO s) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.add(new JLabel("Step 3 of 4 · Choose tickets"));
        if (s.isDoubleFeature()) {
            p.add(new JLabel("Double feature: " + s.getMovieTitle() + " + " + s.getSecondMovieTitle()));
            p.add(new JLabel(s.getTheaterName() + ", " + s.getAreaName() + ", " + UiSupport.day(s.getStartTime().toLocalDate())
                    + ", " + UiSupport.time(s.getStartTime()) + " – " + UiSupport.time(s.getEndTime()) + " and "
                    + UiSupport.time(s.getSecondStartTime()) + " – " + UiSupport.time(s.getSecondEndTime())));
        } else {
            p.add(new JLabel(s.getMovieTitle()));
            p.add(new JLabel(s.getTheaterName() + ", " + s.getAreaName()
                    + (s.getFormatLabel().isEmpty() ? "" : " (" + s.getFormatLabel() + ")") + ", "
                    + UiSupport.day(s.getStartTime().toLocalDate()) + ", "
                    + UiSupport.time(s.getStartTime()) + " – " + UiSupport.time(s.getEndTime())));
        }
        if (!s.getNote().isEmpty()) {
            p.add(new JLabel(s.getNote()));
        }
        return p;
    }
}
