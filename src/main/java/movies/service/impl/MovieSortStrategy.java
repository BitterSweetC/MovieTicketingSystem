package movies.service.impl;

import movies.entity.enums.SortBy;
import movies.entity.po.Movie;

import java.util.Comparator;

interface MovieSortStrategy extends Comparator<Movie> {
    static MovieSortStrategy forSortBy(SortBy sortBy) {
        return sortBy == SortBy.RELEASE_DATE ? new ReleaseDateSort() : new PopularitySort();
    }
}
