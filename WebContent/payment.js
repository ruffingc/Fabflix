document.addEventListener("DOMContentLoaded", () => {
    console.log("Payment Page Loaded");

    $.ajax({
        method: "GET",
        url: "api/shopping-cart",
        success: (resultData) => {
            let totalPrice = 0;
            for (let movie of resultData) {
                totalPrice += movie.price * movie.quantity;
            }
            document.getElementById("cart-total-display").innerText = "Total: $" + totalPrice.toFixed(2);
        },
        error: () => {
            document.getElementById("cart-total-display").innerText = "Failed to load total.";
        }
    });

    document.getElementById("payment-form").addEventListener("submit", function(event) {
        event.preventDefault(); // Stop normal form submit

        const formData = {
            firstName: this.firstName.value,
            lastName: this.lastName.value,
            ccId: this.ccId.value,
            expiration: this.expiration.value
        };

        $.ajax({
            method: "POST",
            url: "api/payment",
            data: formData,
            success: (resultData) => {
                if (resultData.status === "success") {
                    window.location.href = "confirmation.html";
                } else {
                    document.getElementById("error-message").innerText = resultData.message;
                }
            },
            error: () => {
                document.getElementById("error-message").innerText = "Server error, please try again.";
            }
        });
    });
});