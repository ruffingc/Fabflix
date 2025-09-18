document.addEventListener("DOMContentLoaded", () => {
    console.log('Landing Page Connection Works')
    const contextPath = window.location.pathname.split('/')[1];


    function handleSessionData(resultDataString) {
        let resultDataJson = JSON.parse(resultDataString);
        console.log(resultDataString);
        console.log("handle session response");
        console.log(resultDataJson);
        console.log(resultDataJson["sessionID"]);

        // show the session information
        $("#sessionID").text("Session ID: " + resultDataJson["sessionID"]);
        $('#lastAccessTime').text("Last access time: " + resultDataJson["lastAccessTime"]);
    }

    const searchForm = document.getElementById("searchForm");

    // Listens for the form's submit event - when the user presses "Search"
    searchForm.addEventListener("submit", function(event) {
        // Prevents default behavior: reloads the page and sends the input directly to the server.
        event.preventDefault();

        // Grabs the input fields and their values from the form
        // Example name="title" value="...", name="year" value="..."
        const formData = new FormData(searchForm);

        // Construct a URL query string using the search parameters
        const parameters = new URLSearchParams();
        for (const pair of formData.entries()) {
            if (pair[1].trim() !== "") {
                parameters.append(pair[0], pair[1].trim());
            }
        }

        // Redirect to new page with query params (e.g., search-results.html?title=Terminator)
        window.location.href = "movie-list.html?" + parameters.toString();
    })


    // Fetch genres from your backend
    fetch(`/${contextPath}/api/genres`) // Adjust to your servlet/endpoint
        .then(response => response.json())
        .then(genres => {
            const grid = document.getElementById("genreGrid");
            genres.forEach(genre => {
                const card = document.createElement("a");
                card.className = "genre-card";
                card.href = `movie-list.html?genre=${encodeURIComponent(genre.name)}`;
                card.textContent = genre.name;
                grid.appendChild(card);
            });
        });

    // Generate character links A-Z, 0-9, and *
    const characterGrid = document.getElementById("browseByCharacterGrid");
    const characters = [...Array(26)].map((_, i) => String.fromCharCode(65 + i)).concat(
        [...Array(10).keys()].map(i => i.toString()), "*"
    );

    characters.forEach(char => {
        const link = document.createElement("a");
        link.className = "genre-card";
        link.href = `movie-list.html?startsWith=${encodeURIComponent(char)}`;
        link.textContent = char;
        characterGrid.appendChild(link);
    });

    $.ajax("api/index", {
        method: "GET",
        success: handleSessionData
    });
})