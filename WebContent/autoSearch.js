
let autocompleteCache = {};

/*
 * This function is called by the library when it needs to lookup a query.
 *
 * The parameter query is the query string.
 * The doneCallback is a callback function provided by the library, after you get the
 * suggestion list from AJAX, you need to call this function to let the library know.
 */
function handleLookup(query, doneCallback) {
    console.log("autocomplete initiated")

    if (autocompleteCache[query]) {
        console.log("using cached results");
        doneCallback({suggestions: autocompleteCache[query]});
        return;
    }

    console.log("sending AJAX request to backend Java Servlet")

    // sending the HTTP GET request to the Java Servlet endpoint hero-suggestion
    // with the query data
    jQuery.ajax({
        method: "GET",
        // generate the request url from the query.
        // escape the query string to avoid errors caused by special characters
        url: "movie-suggestion?query=" + encodeURIComponent(query),
        success: function(data) {
            // pass the data, query, and doneCallback function into the success handler
            handleLookupAjaxSuccess(data, query, doneCallback)
        },
        error: function(errorData) {
            console.log("lookup ajax error")
            console.log(errorData)
        }
    })
}



/*
 * This function is used to handle the ajax success callback function.
 * It is called by our own code upon the success of the AJAX request
 *
 * data is the JSON data string you get from your Java Servlet
 *
 */
function handleLookupAjaxSuccess(data, query, doneCallback) {
    console.log("This is the data: ", data);
    // parse the string into JSON
    var jsonData = data;
    console.log("lookup ajax successful, results:", jsonData);
    autocompleteCache[query] = jsonData; // Cache the result

    // call the callback function provided by the autocomplete library
    // add "{suggestions: jsonData}" to satisfy the library response format according to
    //   the "Response Format" section in documentation
    doneCallback( { suggestions: jsonData } );
}



/*
 * This function is the select suggestion handler function.
 * When a suggestion is selected, this function is called by the library.
 *
 * You can redirect to the page you want using the suggestion data.
 */
function handleSelectSuggestion(suggestion) {
    console.log("you selected: " + suggestion["value"] + " (ID: " + suggestion["data"]["movieId"] + ")");
    // Redirect to the single movie page
    window.location.href = "single-movie.html?id=" + suggestion["data"]["movieId"];
}


/*
 * This statement binds the autocomplete library with the input box element and
 *   sets necessary parameters of the library.
 *
 * The library documentation can be find here:
 *   https://github.com/devbridge/jQuery-Autocomplete
 *   https://www.devbridge.com/sourcery/components/jquery-autocomplete/
 *
 */
// $('#autocomplete') is to find element by the ID "autocomplete"
$('#autocomplete').autocomplete({
    // documentation of the lookup function can be found under the "Custom lookup function" section
    lookup: function (query, doneCallback) {
        if (query.length < 3) {
            console.log("Input too short, skipping autocomplete request.");
            return;
        }

        handleLookup(query, doneCallback)
    },
    onSelect: function(suggestion) {
        console.log(suggestion)
        handleSelectSuggestion(suggestion)
    },

    // set delay time
    deferRequestBy: 300,
    minChars: 3
})

/*
 * do normal full text search if no suggestion is selected
 */
function handleNormalSearch(query) {
    console.log("doing normal search with query: " + query);

    // Pass a clear flag so that getApiURL knows it's fulltext
    const url = new URL("movie-list.html", window.location.origin);
    url.searchParams.set("query", query);
    url.searchParams.set("searchType", "fulltext");

    const contextPath = "/" + window.location.pathname.split("/")[1];
    window.location.href = `${contextPath}/movie-list.html?query=${encodeURIComponent(query)}&searchType=fulltext`;

}


// bind pressing enter key to a handler function
$('#autocomplete').keypress(function(event) {
    // keyCode 13 is the enter key
    if (event.keyCode === 13) {
        event.preventDefault();
        // pass the value of the input box to the handler function
        handleNormalSearch($('#autocomplete').val())
    }
});

// TODO: if you have a "search" button, you may want to bind the onClick event as well of that button

// Optional: bind to a search button click if you have one
$('#fulltext-search-button').on("click", function() {
    handleNormalSearch($('#autocomplete').val());
});


