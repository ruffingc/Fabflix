document.addEventListener("DOMContentLoaded", () => {
    console.log("Search/Browse Movie Connection Works");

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

    function getApiURL(params) {
        const contextPath = "/" + window.location.pathname.split("/")[1];

        if (params.get("searchType") === "fulltext") {
            return `${contextPath}/api/fulltext?${params.toString()}`;
        }

        if (params.has("title") || params.has("year") || params.has("director") || params.has("starName")) {
            return `${contextPath}/api/search?${params.toString()}`;
        } else if (params.has("genre")) {
            return `${contextPath}/api/movies-by-genre?${params.toString()}`;
        } else if (params.has("startsWith")) {
            return `${contextPath}/api/movies-by-character?${params.toString()}`;
        } else {
            return `${contextPath}/api/search?${params.toString()}`;
        }
    }

    function handleMovieListResult(resultData) {
        console.log("Populating Movie List using resultData (JSON object)");
        console.log("resultData", resultData);

        let movieListTableBodyElement = jQuery('#movie_list_table_body');

        // Populate
        // Find the empty <tbody id="movie_list_table_body">

        for (let i = 0; i < resultData.length; i++) {
            let movie = resultData[i]; // Individual movie object

            // Create a row
            let rowHTML = "<tr>";

            // Title as a link to single-movie.html.
            rowHTML +=
                "<td><a href='single-movie.html?id=" + movie["movie_id"] + "'>" + movie["title"] + " </a></td>";

            rowHTML += "<td>" + movie["year"] + "</td>";
            rowHTML += "<td>" + movie["director"] + "</td>"

            // First 3 genres
            let genres = movie["genres"];
            rowHTML += "<td>";

            if (Array.isArray(genres) && genres.length > 0) {
                for (let i = 0; i < Math.min(3, genres.length); i++) {
                    const genre = genres[i].trim();
                    rowHTML += `<a href='movie-list.html?genre=${encodeURIComponent(genre)}'>${genre}</a>`;

                    // Add comma if it's not the last genre
                    if (i < Math.min(3, genres.length) - 1) {
                        rowHTML += ", ";
                }
                    }
            } else {
                rowHTML += "N/A"; // or leave blank: rowHTML += "";
            }
            rowHTML += "</td>";


            // First 3 stars (plain text; no IDs in JSON yet)
            let stars = movie["stars"];
            let starIds = movie["star_ids"];
            rowHTML += "<td>";


            if(stars === undefined){
                console.log("stars is undefined");
                rowHTML += "</td>";
            } else {
                if (Array.isArray(stars) && Array.isArray(starIds) && stars.length === starIds.length && stars.length > 0) {
                    for (let i = 0; i < Math.min(3, stars.length); i++) {

                        rowHTML +=
                            "<a href='single-star.html?id=" + starIds[i].trim() + "'>" + stars[i].trim() + "</a>";

                        if (i < Math.min(3, stars.length) - 1) {
                            rowHTML += ", "; // add comma between links
                        }
                    }
                } else {
                    rowHTML += "N/A"; // or just leave blank
                }
                rowHTML += "</th>";
            }


            // Rating
            rowHTML += "<td>" + movie["rating"] + "</td>";

            // Cart button column
            rowHTML += "<td><button class='cart-button' data-id='" + movie["movie_id"] + "'>Add</button></td>";

            rowHTML += "</tr>";

            // Append the individual row of movie to the table
            movieListTableBodyElement.append(rowHTML);

        }
    }

    function changePage(direction) {
        const params = new URLSearchParams(window.location.search);

        let currentPage = parseInt(params.get("page")) || 1;
        const newPage = currentPage + direction;

        if (newPage < 1) {
            console.log("Already at first page. Cannot go back.");
            $("#prevButton").prop("disabled", true);
            return;
        }

        params.set("page", newPage);
        const testURL = getApiURL(params);

        $.ajax({
            dataType: "json",
            method: "GET",
            url: testURL,
            success: (resultData) => {
                if (resultData.length === 0) {
                    if (direction > 0) {
                        console.log("No more next pages.");
                        $("#nextButton").prop("disabled", true);
                    }
                    if (direction < 0) {
                        console.log("No previous pages.");
                        $("#prevButton").prop("disabled", true);
                    }
                    // IMPORTANT: don't navigate if no results!
                    return;
                } else {
                    // If valid page, enable both buttons
                    $("#nextButton").prop("disabled", false);
                    $("#prevButton").prop("disabled", false);

                    // Only now do the redirect
                    window.location.href = `movie-list.html?${params.toString()}`;
                }
            },
            error: () => {
                console.log("Failed to load next page data.");
            }
        });
    }


    const currentPage = parseInt(new URLSearchParams(window.location.search).get("page")) || 1;
    if (currentPage <= 1) {
        $("#prevButton").prop("disabled", true);
    }


    document.getElementById("prevButton").addEventListener("click", () => {
        changePage(-1)
    });

    document.getElementById("nextButton").addEventListener("click", () => {
        changePage(1);
    });


    window.applyFiltering = function () {
        const selected = document.getElementById("sortOptions").value;
        const [firstSort, secondSort] = selected.split("_");
        const [sort1, order1] = firstSort.split("-");
        const [sort2, order2] = secondSort.split("-");

        const limit = document.getElementById("limitSelect").value;
        const params = new URLSearchParams(window.location.search);

        params.set("sort1", sort1);
        params.set("order1", order1);
        params.set("sort2", sort2);
        params.set("order2", order2);
        params.set("limit", limit);

        // Always reset to page 1 when re-filtering
        params.set("page", 1);

        window.location.href = `movie-list.html?${params.toString()}`;
    }

    // Decide which servlet to use based on the URL parameters
    const params = new URLSearchParams(window.location.search);
    const sort1 = params.get("sort1");
    const order1 = params.get("order1");
    const sort2 = params.get("sort2");
    const order2 = params.get("order2");
    const limitValue = params.get("limit");

    if (limitValue) {
        document.getElementById("limitSelect").value = limitValue;
    }

    if (sort1 && order1 && sort2 && order2) {
        const selectedValue = `${sort1}-${order1}_${sort2}-${order2}`;
        const dropdown = document.getElementById("sortOptions");

        for (let option of dropdown.options) {
            if (option.value === selectedValue) {
                option.selected = true;
                break;
            }
        }
    }

    // Call the selected servlet
    jQuery.ajax({
        dataType: "json",
        method: "GET",
        url: getApiURL(params),
        success: (resultData) => handleMovieListResult(resultData),
    });

    const movieListParams = window.location.search;
    console.log("Movie List Result Params: " + movieListParams);

    $.ajax({
        method: "POST",
        url: "api/handle-movie-list-state",
        contentType: "application/x-www-form-urlencoded",
        data: "movieListQuery=" + encodeURIComponent(window.location.search),

    });

    $(document).on("click", ".cart-button", handleAddToCartClick);
})