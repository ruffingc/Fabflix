document.addEventListener("DOMContentLoaded", () => {
    console.log('Single Movie Connection Works');

    function handleAddToCartClick(event) {
        const movieId = $(this).data("id");

        $.ajax({
            method: "POST",
            url: "api/shopping-cart",
            data: {
                movieId: movieId,
                delta: 1
            },
            success: () => alert("Added movie to cart!"),
            error: () => alert("Failed to add to cart.")
        })
    }

    function getParameterByName(target) {
        // Get request URL
        let url = window.location.href;
        // Encode target parameter name to url encoding
        target = target.replace(/[\[\]]/g, "\\$&");

        // Ues regular expression to find matched parameter value
        let regex = new RegExp("[?&]" + target + "(=([^&#]*)|&|#|$)"),
            results = regex.exec(url);
        if (!results) return null;
        if (!results[2]) return '';

        // Return the decoded parameter value
        return decodeURIComponent(results[2].replace(/\+/g, " "));
    }

    function handleSingleMovieResult(resultData) {
        console.log("handleSingleMovieListResult: populating Single Movie Page (TITLE) using resultData (JSON Object)")
        // Populate
        // Find the empty:
        // <h1 id = "movie_title">,
        // <tbody id = "single_movie_table_body"
        let movieTitleHeaderElement = jQuery('#movie_title');
        console.log(resultData);
        movieTitleHeaderElement.append(resultData[0]["title"]);

        console.log("handleSingleMovieListResult: populating movie table from resultData");

        let singleMovieBodyElement = jQuery('#single_movie_table_body');
        let rowHTML = "";
        rowHTML += "<tr>";
        rowHTML += "<th>" + resultData[0]["title"] + "</th>";
        rowHTML += "<th>" + resultData[0]["year"] + "</th>";
        rowHTML += "<th>" + resultData[0]["director"] + "</th>";


        let genres = resultData[0]["genres"];
        rowHTML += "<td>";

        if (Array.isArray(genres) && genres.length > 0) {
            for (let i = 0; i < genres.length; i++) {
                const genre = genres[i].trim();
                rowHTML += `<a href='movie-list.html?genre=${encodeURIComponent(genre)}'>${genre}</a>`;
                if (i < genres.length - 1) {
                    rowHTML += ", ";
                }
            }
        } else {
            rowHTML += "N/A"; // or leave blank: rowHTML += "";
        }
        rowHTML += "</td>";


        let stars = resultData[0]["stars"];
        let starIds = resultData[0]["star_ids"];
        rowHTML += "<th>";

        if (Array.isArray(stars) && Array.isArray(starIds) && stars.length === starIds.length && stars.length > 0) {
            for (let i = 0; i < stars.length; i++) {
                rowHTML +=
                    "<a href='single-star.html?id=" + encodeURIComponent(starIds[i].trim()) + "'>" + stars[i].trim() + "</a>";
                if (i < stars.length - 1) {
                    rowHTML += ", ";
                }
            }
        } else {
            rowHTML += "N/A"; // or just leave blank
        }
        rowHTML += "</th>";


        // Rating
        rowHTML += "<th>" + resultData[0]["rating"] + "</th>";

        rowHTML += "<td><button class='cart-button' data-id='" + resultData[0]["movie_id"] + "'>Add</button></td>";


        rowHTML += "</tr>";


        singleMovieBodyElement.append(rowHTML);
    }

    // Get id from URL
    let movieId = getParameterByName('id');

    // Makes the HTTP GET request on registers on success callback function handleSingleMovieResult

    // This jQuery will call doGet function in SingleMovieServlet that will run the SQL query
    // The Query will return a JSON object with all the information needed to populate

    jQuery.ajax({
        dataType: "json",
        method: "GET",
        url: "api/single-movie?id=" + movieId,
        success: (resultData) => handleSingleMovieResult(resultData)
    });

    $(document).on("click", ".cart-button", handleAddToCartClick);

    document.getElementById("backToListBtn").addEventListener("click", () => {
        $.ajax({
            method: "GET",
            url: "api/handle-movie-list-state",
            success: (response) => {
                console.log("Back to list query:", response.movieListQuery);

                if (response.movieListQuery && response.movieListQuery.length > 0) {
                    window.location.href = `movie-list.html${response.movieListQuery}`;
                } else {
                    window.location.href = "movie-list.html";
                }
            }
        });
    });
});