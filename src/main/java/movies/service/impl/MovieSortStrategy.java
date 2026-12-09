package movies.service.impl;

import movies.entity.enums.SortBy;
import movies.entity.po.Movie;

import java.util.Comparator;

interface MovieSortStrategy extends Comparator<Movie> {
    Comparator<Movie> BY_TITLE = Comparator.comparing(Movie::getTitle, String.CASE_INSENSITIVE_ORDER);

    static MovieSortStrategy forSortBy(SortBy sortBy) {
        return sortBy == SortBy.RELEASE_DATE ? new ReleaseDateSort() : new PopularitySort();
    }
}

final class PopularitySort implements MovieSortStrategy {
    private static final Comparator<Movie> ORDER = Comparator.comparingInt(Movie::getViewCount)
            .reversed().thenComparing(BY_TITLE);

    @Override
    public int compare(Movie first, Movie second) {
        return ORDER.compare(first, second);
    }
}

final class ReleaseDateSort implements MovieSortStrategy {
    private static final Comparator<Movie> ORDER = Comparator.comparing(Movie::getReleaseDate)
            .reversed().thenComparing(BY_TITLE);

    @Override
    public int compare(Movie first, Movie second) {
        return ORDER.compare(first, second);
    }
}
