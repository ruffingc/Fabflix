USE moviedb;

DELIMITER $$
    
-- DROP PROCEDURE IF EXISTS add_movie;
-- DROP PROCEDURE IF EXISTS add_genre;
-- DROP PROCEDURE IF EXISTS add_star;
-- DROP PROCEDURE IF EXISTS increment_id;


-- Helper Procedure for new id
CREATE PROCEDURE `increment_id` (
    IN table_name VARCHAR(50),
    OUT new_id VARCHAR(10)
)
BEGIN
    DECLARE max_id VARCHAR(10);
    DECLARE prefix VARCHAR(3);
    DECLARE numeric_part INT;

    SET @max_id = NULL;
    SET @stmt = CONCAT('SELECT MAX(id) INTO @max_id FROM `', table_name, '`;');
    PREPARE stmt FROM @stmt;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;

    SET max_id = @max_id;

    IF max_id IS NOT NULL THEN
        SET prefix = LEFT(max_id, 3);
        SET numeric_part = CAST(SUBSTRING(max_id, 4) AS UNSIGNED) + 1;
        SET new_id = CONCAT(prefix, numeric_part);
    ELSE
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Error: Could not create new id';
    END IF;
END
$$

-- Create helper procedure to add star
CREATE PROCEDURE `add_star` (
    IN p_star VARCHAR(100),
    IN p_movie_id VARCHAR(10),
    IN p_birth_year INTEGER,
    OUT p_star_id VARCHAR(10)
)
BEGIN

    -- Check for existing star. If it does not exist, create new star
    IF NOT EXISTS(SELECT * FROM stars WHERE name = p_star) THEN
       CALL increment_id('stars', p_star_id);
       IF p_birth_year IS NOT NULL THEN
          INSERT INTO stars(id, name, birthYear) VALUES(p_star_id, p_star, p_birth_year);
       ELSE
          INSERT INTO stars(id, name) VALUES(p_star_id, p_star);
       END IF;
    ELSE
        SELECT id INTO p_star_id FROM stars WHERE name = p_star LIMIT 1;
    END IF;
    INSERT INTO stars_in_movies VALUES(p_star_id, p_movie_id);
END
$$

-- Create helper procedure to add genre
CREATE PROCEDURE `add_genre` (
    IN p_genre VARCHAR(32),
    IN p_movie_id VARCHAR(10),
    OUT p_genre_id INTEGER
)
BEGIN

    -- Check for existing genre. If it does not exist, create new genre
    IF NOT EXISTS(SELECT * FROM genres WHERE name = p_genre) THEN
        INSERT INTO genres(name) VALUES(p_genre);
        SET p_genre_id = LAST_INSERT_ID();
    ELSE
        SELECT id INTO p_genre_id FROM genres WHERE name = p_genre LIMIT 1;
    END IF;
    INSERT INTO genres_in_movies VALUES(p_genre_id, p_movie_id);
END
$$

-- Create add movie procedure
CREATE PROCEDURE `add_movie` (
    IN p_title VARCHAR(100),
    IN p_year INTEGER,
    IN p_director VARCHAR(100),
    IN p_star VARCHAR(100),
    IN p_genre VARCHAR(32),
    OUT p_movie_id VARCHAR(10),
    OUT p_star_id VARCHAR(10),
    OUT p_genre_id INTEGER
)
BEGIN
    DECLARE movie_id VARCHAR(10);

    -- Check for duplicates and send an error if duplicate movie
    IF EXISTS(SELECT * FROM movies WHERE title = p_title AND year = p_year AND director = p_director) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Error: Duplicate Movie';
    ELSE
        -- Generate new movie_id
        CALL increment_id('movies', movie_id);
        INSERT INTO movies(id, title, year, director)
        VALUES (movie_id, p_title, p_year, p_director);
        SET p_movie_id = movie_id;

        -- Add star
        CALL add_star(p_star, p_movie_id, NULL, p_star_id);

        -- Add genre
        CALL add_genre(p_genre, p_movie_id, p_genre_id);
    END IF;
END
$$

DELIMITER ;
