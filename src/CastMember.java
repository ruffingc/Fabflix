public class CastMember {
    private final String name;

    private final String movieId;

    public CastMember(String name, String movieId) {
        this.name = name;
        this.movieId = movieId;
    }

    public String getMovieId() {
        return movieId;
    }

    public String getName() {
        return name;
    }

    public String toString() {
        return "Name:" + getName() + ", MovieId:" + getMovieId();
    }
}
