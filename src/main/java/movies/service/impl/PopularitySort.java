package movies.service.impl;

import movies.entity.po.Movie;

import java.util.Comparator;

final class PopularitySort implements MovieSortStrategy {
    private static final Comparator<Movie> ORDER = Comparator.comparingInt(Movie::getViewCount).reversed().thenComparing(BY_TITLE);

    @Override
    public int compare(Movie first, Movie second) {
        return ORDER.compare(first, second);
    }
}
