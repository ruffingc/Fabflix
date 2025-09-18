const star_form = $("#star_form");
const movie_form = $("#movie_form");
const metadata_container = $("#metadata");

function handleStarResult(resultDataString) {
    const resultDataJSON = JSON.parse(resultDataString);

    console.log("Handle Add Star Response");
    console.log(resultDataJSON);
    console.log(resultDataJSON["status"]);

    if (resultDataJSON["status"] == "success") {
        alert("Star successfully added \n" +
        `Star ID: ${resultDataJSON["starId"]}`);
    } else {
        alert("Failed to add star: " + resultDataJSON["message"]);
        console.log("Error Message: ");
        console.log(resultDataJSON["message"]);
    }
}

function handleStarSubmit(formSubmitEvent) {
    console.log("Submit Star Form");
    formSubmitEvent.preventDefault();

    $.ajax("../api/add-star", {
        method: "POST",
        data: star_form.serialize(),
        success: handleStarResult
    });
}

function handleMovieResult(resultDataString) {
    const resultDataJSON = JSON.parse(resultDataString);

    console.log("Handle Add Movie Response");
    console.log(resultDataJSON);
    console.log(resultDataJSON["status"]);

    if (resultDataJSON["status"] == "success") {
        alert("Movie successfully added\n" +
            `Movie ID: ${resultDataJSON["movieId"]}\n` +
            `Star ID: ${resultDataJSON["starId"]}\n` +
            `Genre ID: ${resultDataJSON["genreId"]}\n`);
    } else {
        alert("Failed to add movie: " + resultDataJSON["message"]);
        console.log("Error Message: ");
        console.log(resultDataJSON["message"]);
    }
}

function handleMovieSubmit(formSubmitEvent) {
    console.log("Submit Movie Form");
    formSubmitEvent.preventDefault();

    $.ajax("../api/add-movie", {
        method: "POST",
        data: movie_form.serialize(),
        success: handleMovieResult
    });
}

function loadMetadata(resultDataString) {
    const resultDataJSON = JSON.parse(resultDataString);

    console.log("Loading Metadata");
    console.log(resultDataJSON["status"]);
    console.log(resultDataJSON);
    if (resultDataJSON["status"] == "success") {
        const tables = resultDataJSON["tables"];
        tables.forEach((table) => {
            const metadata_table = $("<table><tr><th>Field</th><th>Type</th><th>Null</th><th>Key</th><th>Default</th><th>Extra</th></tr></table>");

            const tableObjects = resultDataJSON[table];
            tableObjects.forEach((tableObject) => {
                const tableRow = $("<tr></tr>");
                tableRow.append($(`<td>${tableObject["Field"]}</td>`));
                tableRow.append($(`<td>${tableObject["Type"]}</td>`));
                tableRow.append($(`<td>${tableObject["Null"]}</td>`));
                tableRow.append($(`<td>${tableObject["Key"]}</td>`));
                tableRow.append($(`<td>${tableObject["Default"]}</td>`));
                tableRow.append($(`<td>${tableObject["Extra"]}</td>`));
                metadata_table.append(tableRow);
            });
            const table_div = $(`
            <div style="margin-top: 40px;">
              <h3 style="text-align: center; color: #2f2f2f; margin-bottom: 15px;">${table}</h3>
            </div>
            `);
            table_div.append(metadata_table);
            metadata_container.append(table_div);
        });
    } else {
        console.log("Error Message: ");
        console.log(resultDataJSON["message"]);
        $("#error_message").text(resultDataJSON["message"]);
    }
}

$.ajax("../api/metadata", {
    method: "GET",
    success: loadMetadata
});

star_form.submit(handleStarSubmit);
movie_form.submit(handleMovieSubmit);
