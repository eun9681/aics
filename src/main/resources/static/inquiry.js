const form = document.querySelector("main form");
const input = form.elements.content;
const statusText = form.querySelector(".status");
const result = document.querySelector("main article");
const sources = result.querySelector(".sources");
const sourceList = sources.querySelector("ul");
const button = form.querySelector("button");

form.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (button.disabled) return;

    const content = input.value.trim();
    if (!content) {
        setStatus("문의 내용을 입력해 주세요.", true);
        input.focus();
        return;
    }

    button.disabled = true;
    setStatus("안내문을 검색하고 답변을 작성하는 중입니다.");

    try {
        const response = await fetch("/api/inquiries", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ content })
        });
        const inquiry = await response.json().catch(() => null);
        if (!response.ok || !inquiry) {
            setStatus(inquiry?.message || "문의를 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.", true);
            return;
        }

        showLines(result.querySelector(".answer"), inquiry.answer);
        sourceList.replaceChildren(...inquiry.sources.map(renderSource));
        sources.hidden = inquiry.sources.length === 0;
        result.hidden = false;
        setStatus(`문의글이 등록되었습니다. 접수 번호 ${inquiry.id}번`);
        if (input.value.trim() === content) form.reset();
        result.querySelector("h2").focus();
    } catch {
        setStatus("서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.", true);
    } finally {
        button.disabled = false;
    }
});

function setStatus(message, isError = false) {
    statusText.classList.toggle("error", isError);
    statusText.textContent = message;
}

function renderSource(source) {
    const item = document.createElement("li");
    const title = document.createElement("strong");
    title.textContent = `[${source.chunkId}] ${source.title}`;

    const excerpt = document.createElement("p");
    const titleLine = `${source.title}\n`;
    showLines(excerpt, source.text.startsWith(titleLine) ? source.text.slice(titleLine.length) : source.text);
    item.append(title, excerpt);
    return item;
}

function showLines(element, text) {
    element.replaceChildren();
    text.split(/\r?\n/).forEach((line, index) => {
        if (index > 0) element.append(document.createElement("br"));
        element.append(line);
    });
}
