document.addEventListener("DOMContentLoaded", () => {
    console.log('Single Star Connection Works');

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

    function handleSingleStarResult(resultData) {
        console.log("handleSingleStarResult: populating title (star's name) using resultData (JSON Object)")

        let starTitleHeaderElement = jQuery('#star_name_title');
        starTitleHeaderElement.append(resultData[0]["star_name"]);

        console.log("handleSingeStarResult: populating header (star's date of birth) using resultData (JSON Object)")

        let starHeaderElement = jQuery('#star_dob');
        let birthYear = resultData[0]["star_dob"];

        let birthYearDisplay = "Birth Year: ";
        if (!birthYear || birthYear === 0) {
            birthYearDisplay += "N/A";
        } else {
            birthYearDisplay += birthYear;
        }

        let birthYearDisplayHTML = "";
        birthYearDisplayHTML += "<p>" + birthYearDisplay + "</p>";

        starHeaderElement.append(birthYearDisplayHTML);

        console.log("handleSingleStarResult: populating movies")

        let starMovieElement = jQuery('#single_star_table_body')
        let rowHTML = "";

        let movies = resultData[0]["movie"];
        let movieIds = resultData[0]["movie_ids"];

        // Code that helps debug
        // console.log("resultData:", resultData);
        // console.log("movies:", movies);
        // console.log("movieIds:", movieIds);

        rowHTML += "<th>";

        for (let i = 0; i < movies.length; i++) {
            rowHTML +=
                "<a href='single-movie.html?id=" + movieIds[i].trim() + "'>" + movies[i].trim() + "</a>";

            if (i < movies.length - 1) {
                rowHTML += ", "; // add comma between links
            }
        }

        console.log("Not a trimming problem")

        rowHTML += "</th>";

        starMovieElement.append(rowHTML);
    }

    let starId = getParameterByName('id');

    // Make sure that the starId being used is correct (output)
    // console.log("starId", starId);

    jQuery.ajax({
        datatype: "JSON",
        method: "GET",
        url: "api/single-star?id=" + starId,
        success: (resultData) => handleSingleStarResult(resultData)
    });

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