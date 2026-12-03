// Quick-amount chips on the customer top-up form.
document.addEventListener('DOMContentLoaded', function () {
  var input = document.getElementById('amount');
  document.querySelectorAll('.chip[data-amount]').forEach(function (chip) {
    chip.addEventListener('click', function () {
      if (input) { input.value = chip.getAttribute('data-amount'); input.focus(); }
    });
  });
});
