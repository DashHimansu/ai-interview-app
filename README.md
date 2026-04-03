# 🤖 AI Interview System
### Spring Boot 3.3 · Spring AI · OpenAI GPT-5.1 · H2 · Lombok

---

## ✅ Prerequisites
- Java 17+
- Maven 3.8+
- OpenAI API Key

---

## 🚀 Quick Start

```bash
# 1. Set your OpenAI API key (Windows: set OPENAI_API_KEY=sk-...)
export OPENAI_API_KEY=sk-your-key-here

# 2. Run
cd ai-interview-app
mvn spring-boot:run
```

Then open your browser: **http://localhost:8080**

---

## 🔌 API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/interviews/start` | Start interview, get Q1 |
| POST | `/api/interviews/{id}/answer` | Submit answer → feedback + next Q |
| GET  | `/api/interviews/{id}/report` | Full report after all answers |
| GET  | `/api/interviews` | List all interviews |
| GET  | `/api/interviews/completed` | List completed only |
| GET  | `/api/interviews/health` | Health check |
| GET  | `/h2-console` | H2 DB browser (JDBC URL: `jdbc:h2:mem:interviewdb`) |

---

## 📋 Sample API Usage (curl)

**1. Start Interview**
```bash
curl -X POST http://localhost:8080/api/interviews/start \
  -H "Content-Type: application/json" \
  -d '{"candidateName":"Rahul Sharma","topic":"Spring Boot","experienceLevel":"MID"}'
```

**2. Submit Answer**
```bash
curl -X POST http://localhost:8080/api/interviews/1/answer \
  -H "Content-Type: application/json" \
  -d '{"answer":"Spring Boot auto-configures beans using @EnableAutoConfiguration..."}'
```

**3. Get Report**
```bash
curl http://localhost:8080/api/interviews/1/report
```

---

## ⚙️ Configuration (application.properties)

```properties
spring.ai.openai.api-key=${OPENAI_API_KEY}
spring.ai.openai.chat.model=gpt-5.1       # change to gpt-4o if needed
interview.total-questions=5                # number of questions per interview
interview.pass-threshold=6.0              # minimum score to be "qualified"
```

---

## 🗄️ Database Schema (auto-created by Hibernate)

```
interviews
  id, candidate_name, topic, experience_level,
  status, total_questions, current_question_number,
  overall_feedback, rating, qualified,
  started_at, completed_at

interview_qa
  id, interview_id (FK), question_number,
  question, answer, ai_feedback, question_score, answered_at
```

---

## 🧠 How AI is Used

| Stage | Prompt | Output |
|-------|--------|--------|
| Question gen | Topic + level + previous Q context | One technical question |
| Answer eval | Question + candidate's answer | `feedback \|\|\| score` |
| Final report | All Q&As + avg score | 3-4 sentence assessment |

All calls use:
```java
Prompt prompt = new Prompt(promptText);
ChatResponse response = chatModel.call(prompt);
String result = response.getResult().getOutput().getContent().trim();
```

---

## 📊 Sample Report Response

```json
{
  "interviewId": 1,
  "candidateName": "Rahul Sharma",
  "topic": "Spring Boot",
  "experienceLevel": "MID",
  "rating": 7.4,
  "qualified": true,
  "verdict": "✅ QUALIFIED",
  "overallFeedback": "Rahul demonstrated solid Spring Boot knowledge...",
  "passThreshold": "6.0 / 10",
  "durationMinutes": "12 min(s)",
  "qaDetails": [
    {
      "questionNumber": 1,
      "question": "Explain Spring Boot Auto-configuration.",
      "answer": "It automatically configures beans based on classpath...",
      "aiFeedback": "Good answer. Missed mentioning @ConditionalOnClass.",
      "questionScore": 7.5
    }
  ]
}
```
