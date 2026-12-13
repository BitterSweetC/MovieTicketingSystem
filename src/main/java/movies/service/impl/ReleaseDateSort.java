package movies.service.impl;

import movies.entity.po.Movie;

final class ReleaseDateSort implements MovieSortStrategy {

    @Override
    public int compare(Movie first, Movie second) {
        int result = second.getReleaseDate().compareTo(first.getReleaseDate());
        if (result == 0) {
            return first.getTitle().compareToIgnoreCase(second.getTitle());
        }
        return result;
    }
}
