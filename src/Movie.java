import java.util.ArrayList;
import java.util.List;

public class Movie {

    private final String title;

    private final String year;

    private final String XMLid;

    private String SQLid;

    private final List<String> genres;

    private final String director;

    private List<Star> stars;

    public Movie(String title, String id, String year, String director, List<String> genres) {
        this.title = title;
        this.year = year;
        this.XMLid = id;
        this.genres = genres;
        this.director = director;
        this.stars = new ArrayList<>();
        this.SQLid = null;
    }

    public String getTitle() {
        return title;
    }

    public String getYear() {
        return year;
    }

    public String getId() {
        return XMLid;
    }

    public List<String> getGenres() {
        return genres;
    }

    public String getDirector() {
        return director;
    }

    public void setSQLid(String id) {
        this.SQLid = id;
    }

    public String getSQLid() {
        return SQLid;
    }

    private boolean starExists(Star star) {
        for (Star s : stars) {
            if (star.getName().equals(s.getName()) &&
                    (star.getDob() ==  null || s.getDob() == null || star.getDob().equals(s.getDob()))) {
                return true;
            }
        }
        return false;
    }

    public void addStar(Star star) {
        if (!starExists(star)) {
            this.stars.add(star);
        }
    }

    public List<Star> getStars() {
        return stars;
    }

    public String toString() {
        StringBuilder starsString = new StringBuilder();
        for (Star star : stars) {
            starsString.append("{").append(star.toString()).append("}").append(", ");
        }
        return "Title:" + getTitle() + ", " +
                "ID:" + getId() + ", " +
                "Year:" + getYear() + ", " +
                "Dir:" + getDirector() + ", " +
                "Genres:" + String.join(", ", getGenres()) +
                (!stars.isEmpty() ? ", Stars:" + starsString : "");
    }



}
