var donors = [];
var recipients = [];
var matches = [];
var notifications = [];

function goToSection(id){
    document.getElementById(id).scrollIntoView({ behavior:"smooth" });
}

function validPhone(phone){
    return phone.length === 10 && !isNaN(phone);
}

function validIdProof(idProof){
    return idProof.length === 12 && !isNaN(idProof);
}

/* ---------- Talking to the Java server ---------- */

function applyState(state){
    donors = state.donors;
    recipients = state.recipients;
    matches = state.matches;
    notifications = state.notifications;
    renderAll();
}

async function loadData(){
    try{
        var res = await fetch("/api/state");
        applyState(await res.json());
    }
    catch(error){
        alert("Cannot reach the Life Link server. Is run.sh still running?");
    }
}

async function postForm(url, fields){
    try{
        var res = await fetch(url, { method:"POST", body:new URLSearchParams(fields) });
        var data = await res.json();
        if(!res.ok){
            alert(data.error);
            return false;
        }
        applyState(data);
        return true;
    }
    catch(error){
        alert("Cannot reach the Life Link server. Is run.sh still running?");
        return false;
    }
}

/* ---------- Registration ---------- */

async function saveDonor(event){
    event.preventDefault();

    var phone = document.getElementById("donorPhone").value.trim();
    var idProof = document.getElementById("donorIdProof").value.trim();

    if(!validPhone(phone)){
        alert("Please enter a valid 10 digit phone number.");
        return;
    }

    if(!validIdProof(idProof)){
        alert("Please enter a valid 12 digit Aadhaar / Government ID.");
        return;
    }

    var ok = await postForm("/api/donor", {
        name:document.getElementById("donorName").value.trim(),
        age:document.getElementById("donorAge").value,
        gender:document.getElementById("donorGender").value,
        blood:document.getElementById("donorBlood").value,
        organ:document.getElementById("donorOrgan").value,
        medical:document.getElementById("donorMedical").value,
        idProof:idProof,
        phone:phone,
        location:document.getElementById("donorLocation").value.trim()
    });

    if(ok){
        event.target.reset();
        alert("Donor registered successfully.");
    }
}

async function saveRecipient(event){
    event.preventDefault();

    var phone = document.getElementById("recipientPhone").value.trim();

    if(!validPhone(phone)){
        alert("Please enter a valid 10 digit phone number.");
        return;
    }

    var ok = await postForm("/api/recipient", {
        name:document.getElementById("recipientName").value.trim(),
        age:document.getElementById("recipientAge").value,
        gender:document.getElementById("recipientGender").value,
        blood:document.getElementById("recipientBlood").value,
        organ:document.getElementById("recipientOrgan").value,
        condition:document.getElementById("recipientCondition").value,
        phone:phone,
        location:document.getElementById("recipientLocation").value.trim()
    });

    if(ok){
        event.target.reset();
        alert("Recipient registered successfully.");
    }
}

/* ---------- Logins (same as the original) ---------- */

function getStatusClass(status){
    if(status === "Strong Match" || status === "Approved"){
        return "strong";
    }
    if(status === "Good Match" || status === "Pending Review"){
        return "good";
    }
    if(status === "Rejected"){
        return "danger";
    }
    return "review";
}

function maskPhone(phone){
    return "******" + phone.slice(-4);
}

function maskIdProof(idProof){
    return "********" + idProof.slice(-4);
}

function adminLogin(){
    var username = document.getElementById("adminUsername").value.trim();
    var password = document.getElementById("adminPassword").value.trim();
    var message = document.getElementById("adminMessage");

    if(username === "admin" && password === "admin123"){
        document.getElementById("adminLoginBox").classList.add("hidden");
        document.getElementById("adminDashboard").classList.remove("hidden");
        message.innerHTML = "";
        loadData();
        goToSection("admin");
    }
    else{
        message.innerHTML = "Invalid username or password.";
        message.style.color = "red";
    }
}

function adminLogout(){
    document.getElementById("adminDashboard").classList.add("hidden");
    document.getElementById("adminLoginBox").classList.remove("hidden");
    document.getElementById("adminUsername").value = "";
    document.getElementById("adminPassword").value = "";
}

function hospitalLogin(){
    var username = document.getElementById("hospitalUsername").value.trim();
    var password = document.getElementById("hospitalPassword").value.trim();
    var message = document.getElementById("hospitalMessage");

    if(username === "hospital" && password === "hospital123"){
        document.getElementById("hospitalLoginBox").classList.add("hidden");
        document.getElementById("hospitalDashboard").classList.remove("hidden");
        message.innerHTML = "";
        loadData();
        goToSection("hospital");
    }
    else{
        message.innerHTML = "Invalid username or password.";
        message.style.color = "red";
    }
}

function hospitalLogout(){
    document.getElementById("hospitalDashboard").classList.add("hidden");
    document.getElementById("hospitalLoginBox").classList.remove("hidden");
    document.getElementById("hospitalUsername").value = "";
    document.getElementById("hospitalPassword").value = "";
}

/* ---------- Drawing the screens (same as the original) ---------- */

function renderAll(){
    renderStats();
    renderNotifications();
    renderDonors();
    renderRecipients();
    renderAdminMatches();
    renderHospitalMatches();
}

function renderNotifications(){
    var adminBox = document.getElementById("notificationBox");
    var hospitalBox = document.getElementById("hospitalNotificationBox");
    var html = "";

    if(notifications.length === 0){
        html = "<p>No notifications yet.</p>";
    }
    else{
        for(var i = 0; i < notifications.length; i++){
            html += "<p><b>" + notifications[i].date + ":</b> " + notifications[i].message + "</p>";
        }
    }

    adminBox.innerHTML = html;
    hospitalBox.innerHTML = html;
}

function renderStats(){
    document.getElementById("donorCount").innerHTML = donors.length;
    document.getElementById("recipientCount").innerHTML = recipients.length;
    document.getElementById("matchCount").innerHTML = matches.length;

    var pending = 0;
    for(var i = 0; i < matches.length; i++){
        if(matches[i].hospitalStatus === "Pending Review"){
            pending++;
        }
    }

    document.getElementById("pendingCount").innerHTML = pending;
}

function renderDonors(){
    var table = document.getElementById("donorTable");
    table.innerHTML = "<tr><th>ID</th><th>Name</th><th>Blood</th><th>Organ</th><th>Medical</th><th>Phone</th><th>ID Proof</th><th>Location</th><th>Status</th></tr>";

    for(var i = 0; i < donors.length; i++){
        table.innerHTML +=
        "<tr><td>" + donors[i].id + "</td><td>" +
        donors[i].name + "</td><td>" +
        donors[i].blood + "</td><td>" +
        donors[i].organ + "</td><td>" +
        donors[i].medical + "</td><td>" +
        maskPhone(donors[i].phone) + "</td><td>" +
        maskIdProof(donors[i].idProof) + "</td><td>" +
        donors[i].location + "</td><td>" +
        donors[i].status + "</td></tr>";
    }
}

function renderRecipients(){
    var table = document.getElementById("recipientTable");
    table.innerHTML = "<tr><th>ID</th><th>Patient</th><th>Blood</th><th>Organ</th><th>Condition</th><th>Phone</th><th>Location</th></tr>";

    for(var i = 0; i < recipients.length; i++){
        table.innerHTML +=
        "<tr><td>" + recipients[i].id + "</td><td>" +
        recipients[i].name + "</td><td>" +
        recipients[i].blood + "</td><td>" +
        recipients[i].organ + "</td><td>" +
        recipients[i].condition + "</td><td>" +
        maskPhone(recipients[i].phone) + "</td><td>" +
        recipients[i].location + "</td></tr>";
    }
}

function renderAdminMatches(){
    var table = document.getElementById("adminMatchTable");
    table.innerHTML = "<tr><th>Match ID</th><th>Donor</th><th>Recipient</th><th>Organ</th><th>Score</th><th>Match Status</th><th>Reasons</th><th>Hospital Status</th><th>Action</th></tr>";

    for(var i = 0; i < matches.length; i++){
        table.innerHTML +=
        "<tr><td>" + matches[i].id + "</td><td>" +
        matches[i].donorName + "</td><td>" +
        matches[i].recipientName + "</td><td>" +
        matches[i].organ + "</td><td>" +
        matches[i].matchPercent + "%</td><td>" +
        "<span class='badge " + getStatusClass(matches[i].matchStatus) + "'>" + matches[i].matchStatus + "</span></td><td>" +
        matches[i].matchReasons.join(", ") + "</td><td>" +
        "<span class='badge " + getStatusClass(matches[i].hospitalStatus) + "'>" + matches[i].hospitalStatus + "</span></td><td>" +
        "<button onclick='showCaseDetails(" + i + ")'>Details</button>" +
        "<button onclick='generateReport(" + i + ")'>Report</button></td></tr>";
    }
}

function renderHospitalMatches(){
    var table = document.getElementById("hospitalTable");
    table.innerHTML = "<tr><th>Match ID</th><th>Donor</th><th>Recipient</th><th>Organ</th><th>Score</th><th>Match Status</th><th>Status</th><th>Remarks / Documents Needed</th><th>Action</th></tr>";

    for(var i = 0; i < matches.length; i++){
        table.innerHTML +=
        "<tr><td>" + matches[i].id + "</td><td>" +
        matches[i].donorName + "</td><td>" +
        matches[i].recipientName + "</td><td>" +
        matches[i].organ + "</td><td>" +
        matches[i].matchPercent + "%</td><td>" +
        "<span class='badge " + getStatusClass(matches[i].matchStatus) + "'>" + matches[i].matchStatus + "</span></td><td>" +
        "<select id='hospitalStatus" + i + "'>" +
        "<option>Pending Review</option>" +
        "<option>Approved</option>" +
        "<option>Rejected</option>" +
        "<option>Need More Details</option>" +
        "</select></td><td>" +
        "<input type='text' id='hospitalComment" + i + "' value='" + matches[i].hospitalComments + "' placeholder='Remarks or required documents'></td><td>" +
        "<button onclick='updateHospitalStatus(" + i + ")'>Update</button></td></tr>";

        setTimeout(setHospitalSelectValue, 0, i, matches[i].hospitalStatus);
    }
}

function setHospitalSelectValue(index, value){
    var select = document.getElementById("hospitalStatus" + index);
    if(select){
        select.value = value;
    }
}

async function updateHospitalStatus(index){
    var status = document.getElementById("hospitalStatus" + index).value;
    var comments = document.getElementById("hospitalComment" + index).value;

    var ok = await postForm("/api/hospital", {
        id:matches[index].id,
        status:status,
        comments:comments
    });

    if(ok){
        alert("Hospital review updated.");
    }
}

function generateReport(index){
    var match = matches[index];
    var box = document.getElementById("reportBox");

    box.innerHTML =
    "<h3>Match Report</h3>" +
    "<p><b>Match ID:</b> " + match.id + "</p>" +
    "<p><b>Donor:</b> " + match.donorName + "</p>" +
    "<p><b>Recipient:</b> " + match.recipientName + "</p>" +
    "<p><b>Organ:</b> " + match.organ + "</p>" +
    "<p><b>Blood Group:</b> " + match.blood + "</p>" +
    "<p><b>Match Percentage:</b> " + match.matchPercent + "%</p>" +
    "<p><b>Match Status:</b> " + match.matchStatus + "</p>" +
    "<p><b>Match Reasons:</b> " + match.matchReasons.join(", ") + "</p>" +
    "<p><b>Readiness:</b> " + match.readiness + "</p>" +
    "<p><b>Hospital Status:</b> " + match.hospitalStatus + "</p>" +
    "<p><b>Hospital Comments:</b> " + (match.hospitalComments || "No comments") + "</p>" +
    "<p><b>Document Request:</b> " + (match.documentRequest || "Not required") + "</p>" +
    "<p><b>Date:</b> " + match.date + "</p>" +
    "<button onclick='printReport(" + index + ")'>Print / Save PDF</button>";
}

function showCaseDetails(index){
    var match = matches[index];
    var donor = findDonor(match.donorId);
    var recipient = findRecipient(match.recipientId);
    var box = document.getElementById("caseDetailsBox");

    box.innerHTML =
    "<h3>Case Details</h3>" +
    "<p><b>Case:</b> " + match.id + "</p>" +
    "<p><b>Donor:</b> " + match.donorName + " | Age: " + donor.age + " | Phone: " + maskPhone(donor.phone) + "</p>" +
    "<p><b>Recipient:</b> " + match.recipientName + " | Condition: " + recipient.condition + " | Phone: " + maskPhone(recipient.phone) + "</p>" +
    "<p><b>Organ:</b> " + match.organ + " | Blood Group: " + match.blood + "</p>" +
    "<p><b>Score:</b> " + match.matchPercent + "% (" + match.matchStatus + ")</p>" +
    "<p><b>Reasons:</b> " + match.matchReasons.join(", ") + "</p>" +
    "<p><b>Hospital Status:</b> " + match.hospitalStatus + "</p>" +
    "<p><b>Document Request:</b> " + (match.documentRequest || "Not required") + "</p>";
}

function findDonor(id){
    for(var i = 0; i < donors.length; i++){
        if(donors[i].id === id){
            return donors[i];
        }
    }
    return {};
}

function findRecipient(id){
    for(var i = 0; i < recipients.length; i++){
        if(recipients[i].id === id){
            return recipients[i];
        }
    }
    return {};
}

function printReport(index){
    var match = matches[index];
    var reportWindow = window.open("", "_blank");

    reportWindow.document.write(
        "<!DOCTYPE html>" +
        "<html><head><title>LifeLink Match Report</title>" +
        "<style>" +
        "body{font-family:Arial,sans-serif;padding:35px;color:#222;}" +
        "h1{text-align:center;color:#c9182b;}" +
        "table{width:100%;border-collapse:collapse;margin-top:20px;}" +
        "th,td{border:1px solid #999;padding:12px;text-align:left;}" +
        "th{width:35%;background:#f4f4f4;}" +
        ".btn{margin-bottom:20px;background:#c9182b;color:white;border:0;padding:10px 16px;border-radius:6px;}" +
        "@media print{.btn{display:none;}}" +
        "</style></head><body>" +
        "<button class='btn' onclick='window.print()'>Print / Save PDF</button>" +
        "<h1>LifeLink Match Report</h1>" +
        "<table>" +
        "<tr><th>Match ID</th><td>" + match.id + "</td></tr>" +
        "<tr><th>Donor Name</th><td>" + match.donorName + "</td></tr>" +
        "<tr><th>Recipient Name</th><td>" + match.recipientName + "</td></tr>" +
        "<tr><th>Organ</th><td>" + match.organ + "</td></tr>" +
        "<tr><th>Blood Group</th><td>" + match.blood + "</td></tr>" +
        "<tr><th>Match Percentage</th><td>" + match.matchPercent + "%</td></tr>" +
        "<tr><th>Match Status</th><td>" + match.matchStatus + "</td></tr>" +
        "<tr><th>Match Reasons</th><td>" + match.matchReasons.join(", ") + "</td></tr>" +
        "<tr><th>Readiness</th><td>" + match.readiness + "</td></tr>" +
        "<tr><th>Hospital Status</th><td>" + match.hospitalStatus + "</td></tr>" +
        "<tr><th>Hospital Comments</th><td>" + (match.hospitalComments || "No comments") + "</td></tr>" +
        "<tr><th>Document Request</th><td>" + (match.documentRequest || "Not required") + "</td></tr>" +
        "<tr><th>Generated On</th><td>" + new Date().toLocaleString() + "</td></tr>" +
        "</table>" +
        "</body></html>"
    );

    reportWindow.document.close();
    reportWindow.focus();
}

function searchTable(inputId, tableId){
    var search = document.getElementById(inputId).value.toLowerCase();
    var rows = document.getElementById(tableId).getElementsByTagName("tr");

    for(var i = 1; i < rows.length; i++){
        if(rows[i].innerText.toLowerCase().indexOf(search) > -1){
            rows[i].style.display = "";
        }
        else{
            rows[i].style.display = "none";
        }
    }
}

window.onload = function(){
    loadData();
};
