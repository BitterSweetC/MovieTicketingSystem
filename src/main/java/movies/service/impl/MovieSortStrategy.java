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
