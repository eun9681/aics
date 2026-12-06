# school-spring-ai-study

## 인공지능 융합실 실행

MySQL에서 데이터베이스를 만들고, MySQL과 Ollama를 실행합니다.

```sql
CREATE DATABASE IF NOT EXISTS school_ai CHARACTER SET utf8mb4;
```

PowerShell에서 아래 명령을 실행하고 브라우저에서 [융합실 화면](http://localhost:8081/)을 엽니다.
기본 DB 계정은 `root` 설정
MySQL의 실제 비밀번호는 git에 추가하지 않습니다.

```powershell
ollama pull qwen2.5:3b
ollama pull bge-m3
$dbPassword = Read-Host 'root' -AsSecureString
$env:AICS_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $dbPassword).Password
.\gradlew.bat bootRun
```

- 사용 신청은 이름, 희망일, 시작·종료 시간, 목적을 받아 MySQL에 저장하고 접수 번호를 반환합니다.
- 융합실 문의는 `src/main/resources/school-notice.txt`를 문단별로 검색하고, 답변과 참고한 안내문을 저장합니다. 첫 문의 때 안내문을 임베딩합니다.
- 실제 학교 안내를 추가할 때는 안내문에 `## 제목`과 본문을 빈 줄로 구분해 작성한 뒤 앱을 재실행합니다. 기본 자료에는 신청 화면 사용법과 담당자 확인 안내가 들어 있습니다.
- 화면은 `src/main/resources/static`에 있으며, API는 `POST /api/room-applications`와 `POST /api/inquiries`를 사용합니다.
