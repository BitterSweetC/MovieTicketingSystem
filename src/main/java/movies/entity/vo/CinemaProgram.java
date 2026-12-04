package movies.entity.vo;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record CinemaProgram(List<Venue> theaters, List<MovieVO> upcoming, LocalDate today) {
    public record Venue(String id, String name, List<MovieVO> movies, Map<String, List<LocalDate>> dates) {
        @Override public String toString() { return name; }
    }
}
