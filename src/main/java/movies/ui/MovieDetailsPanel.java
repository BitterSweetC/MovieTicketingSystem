package movies.ui;

import movies.entity.vo.MovieVO;
import movies.ui.components.UiSupport;

import javax.swing.*;
import java.awt.*;
import java.net.URL;
import java.time.LocalDate;

/** Movie information and booking actions, grouped at the top of the page. */
public class MovieDetailsPanel extends JPanel {
    private static final Color BACKGROUND = new Color(245, 246, 248);
    private static final Color TEXT = new Color(30, 37, 48);
    private static final Color MUTED = new Color(96, 105, 118);
    private final Navigator navigator;

    public MovieDetailsPanel(Navigator navigator) {
        super(new BorderLayout(0, 20));
        this.navigator = navigator;
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
    }

    public void show(MovieVO movie, String city, LocalDate date, String theaterId) {
        removeAll();
        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        navigation.setOpaque(false);
        JButton back = new JButton("Back to movies");
        back.addActionListener(e -> navigator.showBrowse());
        navigation.add(back);
        add(navigation, BorderLayout.NORTH);

        JPanel info = new JPanel(new BorderLayout(24, 0));
        info.setBackground(Color.WHITE);
        info.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JPanel cover = new JPanel(new BorderLayout());
        cover.setOpaque(false);
        cover.add(poster(movie), BorderLayout.NORTH);
        info.add(cover, BorderLayout.WEST);

        JPanel facts = new JPanel(new GridBagLayout());
        facts.setOpaque(false);
        GridBagConstraints row = new GridBagConstraints();
        row.gridx = 0;
        row.gridy = 0;
        row.weightx = 1;
        row.fill = GridBagConstraints.HORIZONTAL;
        row.anchor = GridBagConstraints.NORTHWEST;
        row.insets = new Insets(0, 0, 10, 0);
        JTextArea title = text(movie.getTitle(), 1);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 26f));
        facts.add(title, row);
        row.gridy++;
        JLabel genres = new JLabel(String.join(", ", movie.getGenres()));
        genres.setForeground(MUTED);
        genres.setFont(genres.getFont().deriveFont(Font.PLAIN, 13f));
        facts.add(genres, row);
        row.gridy++;
        JLabel metadata = new JLabel(movie.getAgeRating() + " · " + movie.getDurationMinutes()
                + " min · " + movie.getLanguage());
        metadata.setForeground(MUTED);
        metadata.setFont(metadata.getFont().deriveFont(Font.PLAIN, 13f));
        facts.add(metadata, row);
        row.gridy++;
        JLabel release = new JLabel("Released " + UiSupport.DATE.format(movie.getReleaseDate()));
        release.setForeground(MUTED);
        release.setFont(release.getFont().deriveFont(Font.PLAIN, 13f));
        facts.add(release, row);
        row.gridy++;
        row.insets = new Insets(16, 0, 8, 0);
        JLabel heading = new JLabel("About the movie");
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 16f));
        facts.add(heading, row);
        row.gridy++;
        row.insets = new Insets(0, 0, 0, 0);
        JTextArea synopsis = text(movie.getDescription(), 7);
        JScrollPane synopsisScroll = new JScrollPane(synopsis);
        synopsisScroll.setBorder(BorderFactory.createEmptyBorder());
        synopsisScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        facts.add(synopsisScroll, row);
        JPanel factsHolder = new JPanel(new BorderLayout());
        factsHolder.setOpaque(false);
        factsHolder.add(facts, BorderLayout.NORTH);
        info.add(factsHolder, BorderLayout.CENTER);

        JPanel purchase = new JPanel(new GridBagLayout());
        purchase.setBackground(Color.WHITE);
        purchase.setBorder(BorderFactory.createEmptyBorder(24, 20, 24, 20));
        GridBagConstraints item = new GridBagConstraints();
        item.gridx = 0;
        item.gridy = 0;
        item.anchor = GridBagConstraints.WEST;
        item.fill = GridBagConstraints.HORIZONTAL;
        item.weightx = 1;
        item.insets = new Insets(0, 0, 12, 0);
        JLabel tickets = new JLabel("Book tickets");
        tickets.setFont(tickets.getFont().deriveFont(Font.BOLD, 20f));
        purchase.add(tickets, item);
        item.gridy++;
        purchase.add(new JLabel(city), item);
        item.gridy++;
        purchase.add(new JLabel(UiSupport.day(date)), item);
        item.gridy++;
        item.insets = new Insets(8, 0, 0, 0);
        JButton buy = new JButton("Choose a showtime");
        buy.setFont(buy.getFont().deriveFont(Font.BOLD, 14f));
        buy.setMargin(new Insets(12, 16, 12, 16));
        buy.addActionListener(e -> navigator.showShowtimes(movie, city, date, theaterId));
        purchase.add(buy, item);

        JPanel content = new JPanel(new GridBagLayout());
        content.setBackground(BACKGROUND);
        GridBagConstraints column = new GridBagConstraints();
        column.gridx = 0;
        column.gridy = 0;
        column.weightx = 1;
        column.fill = GridBagConstraints.HORIZONTAL;
        column.anchor = GridBagConstraints.NORTHWEST;
        content.add(info, column);
        column.gridx = 1;
        column.weightx = 0;
        column.insets = new Insets(0, 20, 0, 0);
        content.add(purchase, column);
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(BACKGROUND);
        page.add(content, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(page);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    private JTextArea text(String value, int rows) {
        JTextArea area = new JTextArea(value, rows, 22);
        area.setFont(UIManager.getFont("Label.font").deriveFont(Font.PLAIN, 14f));
        area.setForeground(TEXT);
        area.setBackground(Color.WHITE);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        return area;
    }

    private JLabel poster(MovieVO movie) {
        JLabel poster = new JLabel("No poster available", JLabel.CENTER);
        poster.setOpaque(true);
        poster.setBackground(new Color(233, 236, 241));
        poster.setForeground(MUTED);
        poster.setPreferredSize(new Dimension(180, 270));
        String file = movie.getPosterFile();
        if (file != null && !file.isBlank() && file.equals(java.nio.file.Path.of(file).getFileName().toString())) {
            URL resource = getClass().getResource("/posters/" + file);
            if (resource != null) {
                ImageIcon source = new ImageIcon(resource);
                if (source.getIconWidth() > 0 && source.getIconHeight() > 0) {
                    double scale = Math.min(180.0 / source.getIconWidth(), 270.0 / source.getIconHeight());
                    poster.setIcon(new ImageIcon(source.getImage().getScaledInstance(
                            Math.max(1, (int) (source.getIconWidth() * scale)),
                            Math.max(1, (int) (source.getIconHeight() * scale)), Image.SCALE_SMOOTH)));
                    poster.setText("");
                }
            }
        }
        return poster;
    }
}
