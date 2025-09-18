document.addEventListener("DOMContentLoaded", () => {
    console.log('Employee Login Form Connection Works');

    const login_form = $("#login_form");

    function handleLoginResult(resultDataString) {
        const resultDataJSON = resultDataString;

        console.log("handle login response");
        console.log(resultDataJSON);
        console.log(resultDataJSON["status"]);

        if (resultDataJSON["status"] === "success") {
            window.location.replace("operations.html");
        } else {
            console.log("show error message");
            console.log(resultDataJSON["message"]);
            $('#login_error_message').text(resultDataJSON["message"]);
        }
    }

    function submitLoginForm(formSubmitEvent) {
        console.log("submit login form");
        formSubmitEvent.preventDefault();
        console.log("MONKEY SEE");

        $.ajax("../api/dashboard-login", {
            method: "POST",
            data: login_form.serialize(),
            dataType: "json",
            success: (e) => {
                handleLoginResult(e);
            },
            error: (e) => console.error(e)
        });

        console.log("MONKEY DO");
    }
    login_form.submit(submitLoginForm)
    console.log("Form event handler is attached");
})