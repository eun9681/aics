const searchForm = document.forms.namedItem("search");
const uploadForm = document.forms.namedItem("upload");
const studentInput = searchForm.elements.studentNumber;
const applications = uploadForm.elements.applicationId;
const statusText = document.querySelector("main .status");
let foundStudent = "";

studentInput.addEventListener("input", () => {
    foundStudent = "";
    uploadForm.hidden = true;
    showStatus("");
});

searchForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const button = searchForm.querySelector("button");
    if (button.disabled) return;

    const studentNumber = studentInput.value.trim();
    uploadForm.hidden = true;
    foundStudent = "";
    button.disabled = true;
    showStatus("신청 내역을 찾는 중입니다.");

    try {
        const response = await fetch("/api/room-applications/checkout/search", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ studentNumber })
        });
        const result = await response.json();
        if (studentInput.value.trim() !== studentNumber) return;
        if (!response.ok) {
            showStatus(result.message || "신청 내역을 찾지 못했습니다.", true);
            return;
        }
        if (result.length === 0) {
            showStatus("이 학번으로 사진을 등록할 신청 내역이 없습니다.");
            return;
        }

        uploadForm.reset();
        applications.replaceChildren(new Option("사용 날짜와 시간 선택", ""));
        for (const application of result) {
            const start = application.startTime.slice(0, 5);
            const end = application.endTime.slice(0, 5);
            applications.add(new Option(`${application.visitDate} ${start}~${end}`, application.id));
        }
        foundStudent = studentNumber;
        uploadForm.hidden = false;
        showStatus("");
        applications.focus();
    } catch {
        showStatus("신청 내역을 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.", true);
    } finally {
        button.disabled = false;
    }
});

uploadForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const button = uploadForm.querySelector("button");
    if (button.disabled || !foundStudent) return;

    const id = applications.value;
    const fields = new FormData(uploadForm);
    fields.delete("applicationId");
    fields.set("studentNumber", foundStudent);
    button.disabled = true;
    studentInput.disabled = true;
    searchForm.querySelector("button").disabled = true;
    showStatus("퇴실 사진을 등록하는 중입니다.");

    try {
        const response = await fetch(`/api/room-applications/${encodeURIComponent(id)}/checkout-photo`, {
            method: "POST",
            body: fields
        });
        if (!response.ok) {
            const result = await response.json().catch(() => null);
            showStatus(result?.message || "사진을 등록하지 못했습니다.", true);
            return;
        }

        uploadForm.reset();
        uploadForm.hidden = true;
        foundStudent = "";
        showStatus("퇴실 사진이 등록되었습니다.");
    } catch {
        showStatus("서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.", true);
    } finally {
        button.disabled = false;
        studentInput.disabled = false;
        searchForm.querySelector("button").disabled = false;
    }
});

function showStatus(message, error = false) {
    statusText.textContent = message;
    statusText.classList.toggle("error", error);
}
