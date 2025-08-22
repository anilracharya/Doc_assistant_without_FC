# Doctor Assistant (Completion API only)

A minimal Java console app that demonstrates a clinic chatbot *without* function calling.
It uses a 2-step loop: (1) planner JSON, (2) execute + final reply.
Database is H2 (embedded) with seeded doctors and availability.

## Run

```bash
# prerequisites: Java 17+, Maven 3.9+
export OPENAI_API_KEY=sk-...            # your key
export LLM_MODEL=gpt-3.5-turbo-instruct # or your provider's model id
export LLM_COMPLETIONS_URL=https://api.openai.com/v1/completions

mvn -q -e exec:java
```

Try these conversations:
- "Hi can I have an appointment with Dr X tomorrow at 10 AM"
- "I have rashes. Which doctor should I see?"
- "I fell playing badminton, need an orthopedics doctor today."
