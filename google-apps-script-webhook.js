// Paste this code into https://script.google.com and deploy as Web App (Access: Anyone)
function doPost(e) {
  try {
    var data = JSON.parse(e.postData.contents);
    var recipient = data.toEmail || Session.getActiveUser().getEmail();
    var source = data.source || "Phone Alert";
    var sender = data.sender || "Unknown";
    var message = data.message || "";
    var timestamp = data.timestamp || new Date().toLocaleString();

    var subject = "[" + source + "] New message from " + sender;
    var body = "Source: " + source + "\n" +
               "From: " + sender + "\n" +
               "Time: " + timestamp + "\n\n" +
               "Content:\n" + message + "\n\n" +
               "--- Sent automatically by My AI Assistant ---";

    GmailApp.sendEmail(recipient, subject, body);

    return ContentService.createTextOutput(JSON.stringify({ status: "success" }))
      .setMimeType(ContentService.MimeType.JSON);
  } catch (err) {
    return ContentService.createTextOutput(JSON.stringify({ status: "error", message: err.toString() }))
      .setMimeType(ContentService.MimeType.JSON);
  }
}
