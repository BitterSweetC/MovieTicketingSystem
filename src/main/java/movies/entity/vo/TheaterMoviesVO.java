package movies.entity.vo;

import java.util.List;

/** A theater and the movies with upcoming shows on the selected day. */
public record TheaterMoviesVO(String theaterId, String name, String address,
                              String venueLabel, List<MovieVO> movies) {
}
