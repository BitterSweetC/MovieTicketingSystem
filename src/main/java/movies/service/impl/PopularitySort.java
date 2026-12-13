package movies.service.impl;

import movies.entity.po.Movie;

final class PopularitySort implements MovieSortStrategy {

    @Override
    public int compare(Movie first, Movie second) {
        int result = Integer.compare(second.getViewCount(), first.getViewCount());
        if (result == 0) {
            return first.getTitle().compareToIgnoreCase(second.getTitle());
        }
        return result;
    }
}
