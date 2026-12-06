const form = document.querySelector("main form");
const statusText = form.querySelector(".status");
const button = form.querySelector("button");

form.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (button.disabled) return;

    const fields = Object.fromEntries(new FormData(form));
    fields.applicantName = fields.applicantName.trim();
    fields.purpose = fields.purpose.trim();
    button.disabled = true;
    statusText.classList.remove("error");
    statusText.textContent = "신청서를 저장하는 중입니다.";

    try {
        const response = await fetch("/api/room-applications", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(fields)
        });
        const receipt = await response.json().catch(() => null);
        if (!response.ok || !receipt?.id) {
            statusText.classList.add("error");
            statusText.textContent = receipt?.message || "신청서를 저장하지 못했습니다.";
            return;
        }

        form.reset();
        statusText.textContent = "신청이 접수되었습니다. 퇴실 사진은 학번으로 신청을 찾아 등록할 수 있습니다.";
    } catch {
        statusText.classList.add("error");
        statusText.textContent = "서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.";
    } finally {
        button.disabled = false;
    }
});
