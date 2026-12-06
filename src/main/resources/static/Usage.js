const form = document.querySelector("main form");
const dateInput = form.elements.date;
const button = form.querySelector("button");
const count = document.querySelector(".people strong");
const rows = document.querySelector("tbody");
const message = document.querySelector('[role="status"]');

form.addEventListener("submit", (event) => {
    event.preventDefault();
    loadUsage();
});

loadUsage();

async function loadUsage() {
    if (button.disabled) return;

    const query = dateInput.value ? `?date=${dateInput.value}` : "";
    button.disabled = true;
    dateInput.disabled = true;
    count.textContent = "조회 중";
    rows.replaceChildren();
    message.textContent = "";

    try {
        const response = await fetch(`/api/room-applications/status${query}`, { cache: "no-store" });
        if (!response.ok) {
            throw new Error("사용 현황을 불러오지 못했습니다.");
        }
        const data = await response.json();
        dateInput.value = data.date;
        count.textContent = `${data.currentCount}명`;

        for (const application of data.applications) {
            const row = rows.insertRow();
            row.insertCell().textContent = application.startTime.slice(0, 5);
            row.insertCell().textContent = application.endTime.slice(0, 5);
            row.insertCell().textContent = application.photoUploaded ? "등록 완료" : "미등록";
        }
        message.textContent = data.applications.length
            ? `신청 ${data.applications.length}건`
            : "이 날짜에는 사용 신청이 없습니다.";
    } catch {
        count.textContent = "조회 실패";
        message.textContent = "사용 현황을 불러오지 못했습니다. 잠시 후 다시 조회해 주세요.";
    } finally {
        button.disabled = false;
        dateInput.disabled = false;
    }
}
