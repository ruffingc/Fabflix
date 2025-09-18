document.addEventListener("DOMContentLoaded", () => {
    let cartIsEmpty = true;
    console.log("Cart Connection Works");

    function handleCartData(resultData) {
        console.log("Cart Connection works");
        console.log("Populating Table with Result Data: ", resultData);
        const tableBody = $("#cart-body");
        tableBody.empty();
        let total = 0;

        // If cart is empty, disable checkout immediately
        if (resultData.length === 0) {
            cartIsEmpty = true;
            $("#checkout-button").prop("disabled", true);
            $("#checkout-button").css({
                "background-color": "gray",
                "cursor": "not-allowed"
            });
        } else {
            cartIsEmpty = false;
            $("#checkout-button").prop("disabled", false);
            $("#checkout-button").css({
                "background-color": "#7aa36f",
                "cursor": "pointer"
            });
        }

        resultData.forEach(movie => {
            const lineTotal = movie.price * movie.quantity;
            total += lineTotal;

            const row = `
            <tr>
                <td>${movie.title}</td>
                <td>
                    <div class="quantity-controls">
                        <button class="change-qty" data-id="${movie.id}" data-delta="-1">−</button>
                        ${movie.quantity}
                        <button class="change-qty" data-id="${movie.id}" data-delta="1">+</button>
                    </div>
                </td>
                <td>$${movie.price.toFixed(2)}</td>
                <td>$${lineTotal.toFixed(2)}</td>
                <td>
                    <button class="remove-item" data-id="${movie.id}">Remove</button>
                </td>
            </tr>
        `;
            tableBody.append(row);
        });

        $("#cart-total").text(`$${total.toFixed(2)}`);
    }

    jQuery.ajax({
        dataType: "json",
        method: "GET",
        url: "api/shopping-cart",
        success: (resultData) => handleCartData(resultData),
    });

    // Update quantity
    $(document).on("click", ".change-qty", function () {
        const movieId = $(this).data("id");
        const delta = $(this).data("delta");

        $.post("api/shopping-cart", { movieId, delta }, () => location.reload());
    });

    // When user clicks "Proceed to payment" button
    $("#checkout-button").click(function() {
        if (cartIsEmpty) {
            alert("Your cart is empty! Please add some movies first.");
        } else {
            window.location.href = "payment.html";
        }
    });

    // Remove item
    $(document).on("click", ".remove-item", function () {
        const movieId = $(this).data("id");

        $.post("api/shopping-cart", { movieId, remove: true }, () => location.reload());
    });
})