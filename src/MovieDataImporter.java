import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.sql.*;
import java.util.*;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import org.xml.sax.InputSource;

public class MovieDataImporter {
    private static final String JDBC_URL = "jdbc:mysql://localhost:3306/moviedb?useSSL=false";
    private static final String DB_USER = "mytestuser";
    private static final String DB_PASS = "My6$Password";

    private Connection conn;
    private Set<String> movieCache = new HashSet<>();
    private Map<String,Integer> genreCache = new HashMap<>();
    private Map<String,String>  starCache = new HashMap<>();
    private List<String> errors = new ArrayList<>();

    public static void main(String[] args) {
        if (args.length != 3) {
            System.err.println("Usage: java MovieDataImporter <mains.xml> <actors.xml> <casts.xml>");
            System.exit(1);
        }
        new MovieDataImporter().run(args[0], args[1], args[2]);
    }

    public void run(String mainsFile, String actorsFile, String castsFile) {
        try {
            connect();
            loadCaches();
            parseMovies(mainsFile);
            parseActors(actorsFile);
            parseCastings(castsFile);
            conn.commit();
            printErrors();
        } catch (Exception e) {
            if (conn != null) {
                try
                { conn.rollback();
                } catch (SQLException ignored) {

                }
            }
            e.printStackTrace();
        } finally {
            close();
        }
    }

    private void connect() throws SQLException {
        conn = DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASS);
        conn.setAutoCommit(false);
    }

    private void loadCaches() throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id FROM movies")) {
            while (rs.next()) movieCache.add(rs.getString("id"));
        }
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id,name FROM genres")) {
            while (rs.next()) genreCache.put(rs.getString("name"), rs.getInt("id"));
        }
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id,name FROM stars")) {
            while (rs.next()) starCache.put(rs.getString("name"), rs.getString("id"));
        }
    }

    private Document parseXML(String path) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setValidating(false);
        DocumentBuilder b = f.newDocumentBuilder();
        try (InputStreamReader r = new InputStreamReader(
                new FileInputStream(path), "ISO-8859-1")) {
            return b.parse(new InputSource(r));
        }
    }
    private void parseMovies(String mainsFile) {
        String movieSql = "INSERT INTO movies(id,title,year,director) VALUES (?,?,?,?)";
        String genreSql = "INSERT INTO genres(name) VALUES(?)";
        String linkSql = "INSERT INTO genres_in_movies(genreId,movieId) VALUES(?,?)";

        try (PreparedStatement movieStmt = conn.prepareStatement(movieSql);
             PreparedStatement genreStmt = conn.prepareStatement(genreSql, Statement.RETURN_GENERATED_KEYS);
             PreparedStatement gimStmt = conn.prepareStatement(linkSql)) {

            Document doc = parseXML(mainsFile);
            NodeList dfs = doc.getElementsByTagName("directorfilms");

            for (int i = 0; i < dfs.getLength(); i++) {
                Element df = (Element) dfs.item(i);
                String directorName = getTagValue(df, "dirname");
                if (directorName == null) directorName = "Unknown";

                NodeList films = df.getElementsByTagName("film");
                for (int j = 0; j < films.getLength(); j++) {
                    Element film = (Element) films.item(j);

                    String movieId = getTagValue(film, "fid");
                    if (movieId == null || movieId.isEmpty()) {
                        errors.add("Missing <fid> for a <film> element");
                        continue;
                    }

                    if (!movieCache.contains(movieId)) {
                        movieStmt.setString(1, movieId);
                        movieStmt.setString(2, getTagValue(film, "t"));
                        Integer year = parseIntOrNull(getTagValue(film, "year"), "year");
                        if (year != null) movieStmt.setInt(3, year);
                        else movieStmt.setInt(3, 0);
                        movieStmt.setString(4, directorName);
                        movieStmt.executeUpdate();
                        movieCache.add(movieId);
                    }

                    NodeList catsContainers = film.getElementsByTagName("cats");
                    if (catsContainers.getLength() > 0) {
                        Element catsEl = (Element) catsContainers.item(0);
                        NodeList catList = catsEl.getElementsByTagName("cat");

                        for (int k = 0; k < catList.getLength(); k++) {
                            String genreName = catList.item(k).getTextContent().trim();
                            if (genreName.isEmpty()) {
                                errors.add("Empty <cat> for film " + movieId);
                                continue;
                            }

                            Integer gid = genreCache.get(genreName);
                            if (gid == null) {
                                genreStmt.setString(1, genreName);
                                genreStmt.executeUpdate();
                                try (ResultSet rs = genreStmt.getGeneratedKeys()) {
                                    if (rs.next()) {
                                        gid = rs.getInt(1);
                                        genreCache.put(genreName, gid);
                                    }
                                }
                            }

                            gimStmt.setInt(1, gid);
                            gimStmt.setString(2, movieId);
                            gimStmt.addBatch();
                        }
                    }
                }
                gimStmt.executeBatch();
            }
            gimStmt.executeBatch();
        } catch (Exception e) {
            errors.add("Error parsing movies: " + e.getMessage());
        }
    }


    private void parseActors(String actorsFile) {
        String sql = "INSERT INTO stars(id,name,birthYear) VALUES(?,?,?)";
        try (PreparedStatement starStmt = conn.prepareStatement(sql)) {
            Document doc = parseXML(actorsFile);
            NodeList actors = doc.getElementsByTagName("actor");

            for (int i = 0; i < actors.getLength(); i++) {
                Element a = (Element) actors.item(i);
                String starId = getTagValue(a, "id");
                String name = getTagValue(a, "stagename");
                Integer birthYr = parseIntOrNull(getTagValue(a, "birthyear"), "birthyear");

                if (starId == null || name == null) {
                    errors.add("Invalid <actor> (missing id or stagename)");
                    continue;
                }
                if (!starCache.containsKey(name)) {
                    starStmt.setString(1, starId);
                    starStmt.setString(2, name);
                    if (birthYr != null)
                        starStmt.setInt(3, birthYr);
                    else
                        starStmt.setNull(3, Types.INTEGER);
                    starStmt.executeUpdate();
                    starCache.put(name, starId);
                }
            }
        } catch (Exception e) {
            errors.add("Error parsing actors: " + e.getMessage());
        }
    }

    private void parseCastings(String castsFile) {
        String insertStarSql = "INSERT INTO stars(id,name,birthYear) VALUES (?, ?, NULL)";
        String simSql = "INSERT INTO stars_in_movies(starId,movieId) VALUES (?, ?)";
        Set<String> seenSIM = new HashSet<>();

        try (PreparedStatement insertStarStmt = conn.prepareStatement(insertStarSql);
             PreparedStatement simStmt = conn.prepareStatement(simSql)) {

            Document doc = parseXML(castsFile);
            NodeList mList = doc.getElementsByTagName("m");

            for (int i = 0; i < mList.getLength(); i++) {
                Element m = (Element) mList.item(i);
                String fidRaw = getTagValue(m, "f");
                String actorRaw = getTagValue(m, "a");
                if (fidRaw == null || actorRaw == null) continue;

                String movieId = fidRaw.trim();
                String actorName = actorRaw.trim();

                if (actorName.isEmpty() ||
                        actorName.equalsIgnoreCase("s a") ||
                        actorName.equalsIgnoreCase("sa"))
                    continue;

                if (!movieCache.contains(movieId)) {
                    errors.add("Unknown movie id in casts: " + movieId);
                    continue;
                }

                String starId = starCache.get(actorName);
                if (starId == null) {
                    do {
                        starId = UUID.randomUUID().toString()
                                .replace("-", "")
                                .substring(0, 10);
                    } while (starCache.containsValue(starId));

                    insertStarStmt.setString(1, starId);
                    insertStarStmt.setString(2, actorName);
                    insertStarStmt.executeUpdate();
                    starCache.put(actorName, starId);
                }

                String linkKey = starCache.get(actorName) + ":" + movieId;
                if (!seenSIM.contains(linkKey)) {
                    simStmt.setString(1, starCache.get(actorName));
                    simStmt.setString(2, movieId);
                    simStmt.addBatch();
                    seenSIM.add(linkKey);
                }
            }
            simStmt.executeBatch();

        } catch (Exception e) {
            errors.add("Error parsing casts: " + e.getMessage());
        }
    }

    private String getTagValue(Element parent, String tag) {
        NodeList nl = parent.getElementsByTagName(tag);
        if (nl.getLength() == 0) return null;
        String txt = nl.item(0).getTextContent();
        return (txt == null ? null : txt.trim());
    }

    private Integer parseIntOrNull(String s, String field) {
        if (s == null || s.isEmpty()) return null;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            errors.add("Invalid integer for " + field + ": " + s);
            return null;
        }
    }

    private void printErrors() {
        if (!errors.isEmpty()) {
            System.err.println("Issues encountered during xml import:");
            errors.forEach(System.err::println);
        }
    }

    private void close() {
        try {
            if (conn != null && !conn.isClosed()) conn.close();
        } catch (SQLException ignored) {}
    }
}
